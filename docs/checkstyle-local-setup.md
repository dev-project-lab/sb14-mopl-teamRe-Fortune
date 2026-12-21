# Checkstyle 로컬 적용 가이드

커밋 전에 코드 스타일 위반을 IntelliJ에서 바로 잡기 위한 설정입니다. `.idea/` 폴더는 Git에 올라가지 않으므로 **팀원 각자 한 번씩** 설정해야 합니다.

## 한눈에 보기

| 단계 | 하는 일 | 효과 |
| --- | --- | --- |
| 1. Git hook 연결 | `core.hooksPath` 지정 | 위반이 있으면 커밋이 막힘 |
| 2. 포매터 가져오기 | `intellij-formatter.xml` 적용 | IntelliJ 정렬 결과가 규칙과 일치 |
| 3. Checkstyle 플러그인 | 규칙 파일 등록 | 코드 작성 중 위반을 실시간 표시 |
| 4. 저장 시 자동 정리 | Actions on Save | 저장만 해도 포맷·import 정리 |
| 5. 충돌 설정 끄기 | google-java-format 등 비활성화 | 포맷이 서로 덮어쓰는 문제 방지 |

## 1. Git hook 연결

저장소 루트에서 한 번만 실행합니다.

```sh
git config --local core.hooksPath .githooks
```

이후 `git commit`을 하면 `.githooks/pre-commit`이 `./gradlew checkstyleMain checkstyleTest`를 실행하고, 위반이 있으면 커밋이 취소됩니다. 커밋 메시지 형식(`Gitmoji타입: 설명`)은 `commit-msg` hook이 검사합니다.

터미널에서 직접 확인하려면 다음을 실행합니다.

```sh
./gradlew checkstyleMain checkstyleTest
```

리포트는 `build/reports/checkstyle/main.html`, `test.html`에서 볼 수 있습니다.

## 2. IntelliJ 코드 스타일 가져오기

규칙 파일과 같은 기준(들여쓰기 4칸, 한 줄 180자, import 순서)으로 IntelliJ가 정렬하도록 합니다.

1. `Settings`(Mac: `⌘,`) → `Editor` → `Code Style` → `Java`
2. 상단 `Scheme` 오른쪽 톱니바퀴 → `Import Scheme` → `IntelliJ IDEA code style XML`
3. `config/checkstyle/intellij-formatter.xml` 선택 → `OK`

import 순서는 아래처럼 정렬됩니다. 그룹 사이에는 빈 줄이 하나씩 들어갑니다.

```java
import static ...;          // 1. static

import java.*;              // 2. java, javax
import org.*;               // 3. org
import net.*;               // 4. net
import com.*;               // 5. 그 외 com
import lombok.*;            // 6. 그 외 라이브러리
import com.sprint.mopl.*;   // 7. 프로젝트 패키지
```

## 3. Checkstyle-IDEA 플러그인

코드를 작성하는 중에 위반을 밑줄로 보여 줍니다.

1. `Settings` → `Plugins` → Marketplace에서 **CheckStyle-IDEA** 설치 후 IDE 재시작
2. `Settings` → `Tools` → `Checkstyle`
3. `Checkstyle version`을 **12.3.0**으로 선택합니다. Gradle(`build.gradle`의 `toolVersion`)과 같아야 CI와 결과가 같습니다.
4. `Scan Scope`는 `Only Java sources (including tests)`를 선택합니다.
5. `Configuration File` 옆 `+`를 눌러 다음처럼 추가합니다.
   - Description: `mopl`
   - `Use a local Checkstyle file` → `config/checkstyle/checkstyle-rules.xml`
   - `Store relative to project location` 체크
   - 다음 화면의 속성 표에서 `suppressionFile` 값을 `config/checkstyle/checkstyle-suppressions.xml`의 절대 경로로 입력합니다. 프로젝트 위치 기준을 쓰려면 `$PROJECT_DIR$/config/checkstyle/checkstyle-suppressions.xml`을 입력합니다.
6. 추가한 `mopl` 항목의 `Active` 체크박스를 켜고 `Apply`

기본으로 들어 있는 `Sun Checks`, `Google Checks`는 팀 규칙과 다르므로 **Active를 꺼 둡니다.**

확인은 하단 `CheckStyle` 탭에서 합니다. `Check Current File`(문서 모양 아이콘)로 현재 파일을, `Check Project`로 전체를 검사합니다.

## 4. 저장 시 자동 정리 (Actions on Save)

`Settings` → `Tools` → `Actions on Save`에서 다음을 켭니다.

- `Reformat code` — 필요하면 `Changed lines`만 선택해 남의 코드를 건드리지 않게 합니다.
- `Optimize imports` — 안 쓰는 import를 지우고 위 순서대로 정렬합니다.
- (선택) `Run code cleanup`

파일 형식은 `Java`만 선택해도 충분합니다. `Cmd+S`(Windows: `Ctrl+S`)를 누를 때 적용됩니다. 자동 저장(`Settings` → `Appearance & Behavior` → `System Settings` → `Save files if the IDE is idle for N seconds`)을 켜 두면 입력을 멈출 때마다 같은 정리가 이뤄집니다.

수동으로는 `Reformat Code`(`⌘⌥L` / `Ctrl+Alt+L`), `Optimize Imports`(`⌃⌥O` / `Ctrl+Alt+O`)를 씁니다.

## 5. 자동 import 설정

`Settings` → `Editor` → `General` → `Auto Import`

- `Add unambiguous imports on the fly` 체크
- `Optimize imports on the fly` 체크
- `Insert imports on paste`는 `All`

`*` 와일드카드 import는 쓰지 않습니다. 포매터 설정(`NAMES_COUNT_TO_USE_IMPORT_ON_DEMAND`)이 이미 개별 import를 하도록 되어 있습니다.

## 6. 충돌하는 설정 끄기

- **google-java-format 플러그인**: 설치되어 있다면 `Settings` → `Other Settings` → `google-java-format Settings`에서 `Enable`을 끕니다. 이 프로젝트의 규칙과 포맷이 달라서 저장할 때마다 서로 덮어씁니다.
- **Save Actions 등 다른 포매터 플러그인**: 4번의 기본 기능과 겹치므로 둘 중 하나만 씁니다.
- **Lombok**: `Settings` → `Plugins`에서 Lombok 플러그인을 확인하고, `Build, Execution, Deployment` → `Compiler` → `Annotation Processors`에서 `Enable annotation processing`을 켭니다.

## 자주 나오는 위반과 해결

| 메시지 | 원인 | 해결 |
| --- | --- | --- |
| `[import-grouping] Wrong order for '...' import` | import 순서·그룹 구분 | `Optimize Imports`(`⌃⌥O`) |
| `[import-grouping] '...' should be separated from previous imports` | 그룹 사이 빈 줄 없음 | `Optimize Imports` |
| `[indentation-space] Indent must use space characters` | 탭 문자 사용 | `Reformat Code` |
| `LineLength` | 180자 초과 | 줄바꿈 |

저장·정리 후에도 위반이 남으면 `./gradlew checkstyleMain checkstyleTest`로 CI와 같은 결과를 확인하세요.

## 문제가 생기면

- **IDE에는 위반이 안 보이는데 커밋이 막힐 때**: 플러그인의 Checkstyle 버전이 12.3.0인지, `mopl` 구성이 `Active`인지, `suppressionFile` 경로가 맞는지 확인합니다.
- **hook이 안 도는 경우**: `git config --local core.hooksPath`가 `.githooks`를 출력해야 합니다. Windows는 Git Bash에서 실행하세요.
- **급할 때 hook 우회**: `git commit --no-verify`는 가능하지만 CI의 `build` 검사에서 같은 위반으로 실패합니다. 쓰지 않는 것을 권장합니다.
- 규칙 자체를 바꿔야 할 때는 `config/checkstyle/checkstyle-rules.xml`을 수정하는 PR을 올려 팀과 합의합니다. 파일 단위 예외는 `checkstyle-suppressions.xml`에 등록합니다.
