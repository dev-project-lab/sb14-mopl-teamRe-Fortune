package com.sprint.mopl.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.core.domain.JavaModifier.PRIVATE;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import org.springframework.transaction.annotation.Transactional;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import jakarta.persistence.Entity;

import com.sprint.mopl.common.event.DomainEvent;

/**
 * 팀 컨벤션 중 코드만 보고 판단할 수 있는 규칙. 어기면 빌드가 실패한다.
 */
@AnalyzeClasses(packages = "com.sprint.mopl", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String ROOT = "com.sprint.mopl.";

    @ArchTest
    static final ArchRule CONTROLLER_CALLS_FACADE_ONLY = noClasses()
        .that().haveSimpleNameEndingWith("Controller")
        .and().doNotHaveSimpleName("SseController") // SSE 는 Facade 없이 Service 를 직접 부른다 (docs/architecture.md)
        .should().dependOnClassesThat(ours("Service"))
        .because("Controller 는 자기 도메인의 Facade 만 호출합니다");

    @ArchTest
    static final ArchRule FACADE_DOES_NOT_CALL_FACADE = noClasses()
        .that().haveSimpleNameEndingWith("Facade")
        .should().dependOnClassesThat(ours("Facade"))
        .because("다른 도메인은 port/in 인터페이스로 호출합니다");

    @ArchTest
    static final ArchRule SERVICE_DOES_NOT_CALL_SERVICE = noClasses()
        .that().haveSimpleNameEndingWith("Service")
        .should().dependOnClassesThat(ours("Service"))
        .because("여러 도메인을 조합하는 일은 Facade 가 맡습니다");

    @ArchTest
    static final ArchRule SERVICE_STAYS_IN_ITS_DOMAIN = classes()
        .that().haveSimpleNameEndingWith("Service")
        .should(beUsedOnlyInItsDomain())
        .because("다른 도메인은 port/in 인터페이스로 호출합니다");

    @ArchTest
    static final ArchRule REPOSITORY_STAYS_IN_ITS_DOMAIN = classes()
        .that().haveSimpleNameEndingWith("Repository")
        .should(beUsedOnlyInItsDomain())
        .because("다른 도메인의 테이블은 그 도메인의 port/in 으로만 읽고 씁니다");

    @ArchTest
    static final ArchRule DOMAINS_ARE_FREE_OF_CYCLES = slices()
        .matching(ROOT + "(*)..")
        .should().beFreeOfCycles()
        .because("도메인끼리 서로 물고 돌면 안 됩니다. 되돌아가는 호출은 이벤트로 바꿉니다");

    @ArchTest
    static final ArchRule COMMON_DOES_NOT_KNOW_DOMAINS = noClasses()
        .that().resideInAPackage(ROOT + "common..")
        .should().dependOnClassesThat(describe("도메인 코드",
            type -> type.getPackageName().startsWith(ROOT) && !domainOf(type).equals("common")))
        .because("common 은 모든 도메인이 함께 쓰는 코드입니다. 필요하면 common 에 인터페이스를 두고 도메인이 구현합니다");

    @ArchTest
    static final ArchRule SERVICE_DOES_NOT_RETURN_ENTITY = methods()
        .that().areDeclaredInClassesThat().haveSimpleNameEndingWith("Service")
        .and().doNotHaveModifier(PRIVATE)
        .should(notReturnEntity())
        .allowEmptyShould(true) // 아직 Service 에 메서드가 없어도 통과
        .because("Service 밖으로는 record 만 반환합니다. Entity 를 돌려주는 메서드는 private 으로 둡니다");

    @ArchTest
    static final ArchRule EVENT_DOES_NOT_HOLD_ENTITY = fields()
        .that().areDeclaredInClassesThat().areAssignableTo(DomainEvent.class)
        .should(notHoldEntity())
        .because("이벤트에는 Entity 대신 id 등 필요한 값만 담습니다");

    @ArchTest
    static final ArchRule SERVICE_IS_READ_ONLY_BY_DEFAULT = classes()
        .that().haveSimpleNameEndingWith("Service")
        .and(useRepository())
        .should(beReadOnlyTransactional())
        .allowEmptyShould(true) // 아직 Repository 를 쓰는 Service 가 없어도 통과
        .because("Service 클래스에는 @Transactional(readOnly = true), 쓰는 메서드에만 @Transactional 을 붙입니다");

    // 이름만 보면 스프링의 @Service 까지 걸리므로 우리 패키지로 한정한다
    private static DescribedPredicate<JavaClass> ours(String suffix) {
        return describe("우리 " + suffix,
            type -> type.getSimpleName().endsWith(suffix) && type.getPackageName().startsWith(ROOT));
    }

    private static DescribedPredicate<JavaClass> useRepository() {
        return describe("Repository 를 사용", type -> type.getDirectDependenciesFromSelf().stream()
            .anyMatch(use -> ours("Repository").test(use.getTargetClass())));
    }

    private static ArchCondition<JavaClass> beUsedOnlyInItsDomain() {
        return new ArchCondition<>("자기 도메인에서만 쓰인다") {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                type.getDirectDependenciesToSelf().stream()
                    .filter(use -> !domainOf(use.getOriginClass()).equals(domainOf(type)))
                    .forEach(use -> events.add(SimpleConditionEvent.violated(use, use.getDescription())));
            }
        };
    }

    private static ArchCondition<JavaMethod> notReturnEntity() {
        return new ArchCondition<>("Entity 를 반환하지 않는다") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                if (containsEntity(method.getReturnType())) {
                    events.add(SimpleConditionEvent.violated(method,
                        method.getFullName() + " 가 " + method.getReturnType().getName() + " 를 반환합니다"));
                }
            }
        };
    }

    private static ArchCondition<JavaField> notHoldEntity() {
        return new ArchCondition<>("Entity 를 담지 않는다") {
            @Override
            public void check(JavaField field, ConditionEvents events) {
                if (containsEntity(field.getType())) {
                    events.add(SimpleConditionEvent.violated(field,
                        field.getFullName() + " 가 " + field.getType().getName() + " 를 담고 있습니다"));
                }
            }
        };
    }

    private static ArchCondition<JavaClass> beReadOnlyTransactional() {
        return new ArchCondition<>("클래스에 @Transactional(readOnly = true) 가 있다") {
            @Override
            public void check(JavaClass type, ConditionEvents events) {
                boolean readOnly = type.tryGetAnnotationOfType(Transactional.class)
                    .map(Transactional::readOnly)
                    .orElse(false);
                if (!readOnly) {
                    events.add(SimpleConditionEvent.violated(type,
                        type.getName() + " 클래스에 @Transactional(readOnly = true) 가 없습니다"));
                }
            }
        };
    }

    // List<Follow>, Optional<Follow> 처럼 안에 든 타입까지 본다
    private static boolean containsEntity(JavaType type) {
        return type.getAllInvolvedRawTypes().stream().anyMatch(raw -> raw.isAnnotatedWith(Entity.class));
    }

    // com.sprint.mopl.follow.application.service → follow
    private static String domainOf(JavaClass type) {
        String packageName = type.getPackageName();
        return packageName.startsWith(ROOT) ? packageName.substring(ROOT.length()).split("\\.")[0] : packageName;
    }
}
