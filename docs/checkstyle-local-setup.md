# Checkstyle 로컬 적용 가이드

커밋하기 전에 IntelliJ에서 코드 스타일 위반을 바로 잡는 설정입니다. `.idea/` 폴더는 Git에 올라가지 않으므로 **각자 한 번씩** 설정합니다.

## 한눈에 보기

| 할 일 | 효과 |
| --- | --- |
| 1. 커밋 훅 확인 | 위반이 있으면 커밋이 막힘. Gradle을 실행하면 자동으로 켜집니다 |
| 2. 코드 스타일 가져오기 | IntelliJ가 정리한 결과가 규칙과 같아짐 |
| 3. CheckStyle-IDEA 플러그인 | 코드를 쓰는 중에 위반을 밑줄로 표시 (선택) |
| 4. 저장할 때 자동 정리 | 저장만 해도 포맷과 import를 정리 |
| 5. 자동 import | 필요한 import를 자동으로 추가 |
| 6. 충돌하는 설정 끄기 | 다른 도구가 포맷을 덮어쓰는 문제를 막음 |

## 1. 커밋 훅 확인

`./gradlew`를 한 번이라도 실행하거나 IntelliJ가 Gradle 프로젝트를 읽으면 훅이 자동으로 켜집니다. 아래 명령을 실행해 `.githooks`가 나오면 된 것입니다.

```sh
git config --get core.hooksPath
```

아무것도 나오지 않으면 직접 켭니다.

```sh
git config --local core.hooksPath .githooks
```

이제 `git commit`을 하면 `.githooks/pre-commit`이 `./gradlew checkstyleMain checkstyleTest`를 실행하고, 위반이 있으면 커밋을 취소합니다. 커밋 메시지는 `commit-msg` 훅이 검사합니다.

커밋하지 않고 검사만 하려면 다음을 실행합니다.

```sh
./gradlew checkstyleMain checkstyleTest
```

결과는 `build/reports/checkstyle/main.html`과 `test.html`에서 볼 수 있습니다.

## 2. IntelliJ 코드 스타일 가져오기

들여쓰기 4칸, 한 줄 180자, import 순서를 규칙 파일과 같게 맞춥니다.

1. `Settings`(Mac: `⌘,`) → `Editor` → `Code Style` → `Java`
2. 위쪽 `Scheme` 오른쪽 톱니바퀴 → `Import Scheme` → `IntelliJ IDEA code style XML`
3. `config/checkstyle/intellij-formatter.xml` 선택 → `OK`

import는 아래 순서로 정렬됩니다. 묶음 사이에는 빈 줄이 하나씩 들어갑니다.

```text
import static ...           1. static

import java...              2. java

import javax...             3. javax

import org...               4. org

import net...               5. net

import com...               6. 그 외 com

import lombok...            7. 그 외 라이브러리

import com.sprint.mopl...   8. 우리 프로젝트
```

## 3. CheckStyle-IDEA 플러그인

코드를 쓰는 중에 위반을 밑줄로 보여 줍니다. 없어도 커밋할 때 검사합니다.

1. `Settings` → `Plugins` → Marketplace에서 **CheckStyle-IDEA**를 설치하고 IDE를 다시 켭니다.
2. `Settings` → `Tools` → `Checkstyle`로 갑니다.
3. `Checkstyle version`을 **12.3.0**으로 고릅니다. `build.gradle`의 `toolVersion`과 같아야 CI와 결과가 같습니다.
4. `Scan Scope`는 `Only Java sources (including tests)`를 고릅니다.
5. `Configuration File` 옆 `+`를 눌러 다음처럼 추가합니다.
   - Description: `mopl`
   - `Use a local Checkstyle file` → `config/checkstyle/checkstyle-rules.xml`
   - `Store relative to project location` 체크
   - 다음 화면의 `suppressionFile` 값에 `$PROJECT_DIR$/config/checkstyle/checkstyle-suppressions.xml` 또는 그 파일의 전체 경로를 넣습니다.
6. 추가한 `mopl`의 `Active`를 켜고 `Apply`를 누릅니다.

기본으로 들어 있는 `Sun Checks`, `Google Checks`는 팀 규칙과 다르므로 **`Active`를 꺼 둡니다.**

아래쪽 `CheckStyle` 탭에서 `Check Current File`로 지금 파일을, `Check Project`로 전체를 검사합니다.

## 4. 저장할 때 자동 정리 (Actions on Save)

`Settings` → `Tools` → `Actions on Save`에서 다음을 켭니다.

- `Reformat code`: 필요하면 `Changed lines`만 골라 남의 코드를 건드리지 않게 합니다.
- `Optimize imports`: 안 쓰는 import를 지우고 위 순서대로 정렬합니다.

파일 형식은 `Java`만 골라도 됩니다. `⌘S`(Windows: `Ctrl+S`)를 누를 때 적용됩니다.

직접 정리하려면 `Reformat Code`(`⌘⌥L` / `Ctrl+Alt+L`)와 `Optimize Imports`(`⌃⌥O` / `Ctrl+Alt+O`)를 씁니다.

## 5. 자동 import

`Settings` → `Editor` → `General` → `Auto Import`

- `Add unambiguous imports on the fly` 체크
- `Optimize imports on the fly` 체크
- `Insert imports on paste`는 `All`

`import java.util.*`처럼 `*`를 쓰면 검사에 걸립니다. 2번에서 가져온 설정(`CLASS_COUNT_TO_USE_IMPORT_ON_DEMAND`)이 클래스를 하나씩 import하게 해 줍니다. `import static`은 `*`를 써도 됩니다.

## 6. 충돌하는 설정 끄기

- **google-java-format 플러그인**: 설치되어 있다면 `Settings` → `Other Settings` → `google-java-format Settings`에서 `Enable`을 끕니다. 이 프로젝트의 규칙과 달라서 저장할 때마다 서로 덮어씁니다.
- **Save Actions 같은 다른 정리 플러그인**: 4번과 겹치므로 둘 중 하나만 씁니다.
- **Lombok**: `Build, Execution, Deployment` → `Compiler` → `Annotation Processors`에서 `Enable annotation processing`을 켭니다.

## 자주 나오는 위반과 해결

| 메시지 | 원인 | 고치는 법 |
| --- | --- | --- |
| `[import-grouping] Wrong order for '...' import` | import 순서 | `Optimize Imports` |
| `[import-grouping] '...' should be separated from previous imports` | 묶음 사이에 빈 줄이 없음 | `Optimize Imports` |
| `[indentation-space] Indent must use space characters` | 탭 문자 사용 | `Reformat Code` |
| `[line-length-180] Line is longer than 180 characters` | 한 줄이 180자를 넘음 | 줄바꿈 |

정리한 뒤에도 위반이 남으면 `./gradlew checkstyleMain checkstyleTest`로 CI와 같은 결과를 확인합니다.

## 문제가 생기면

- **IntelliJ에는 안 보이는데 커밋이 막힙니다.** 플러그인 버전이 12.3.0인지, `mopl`이 `Active`인지, `suppressionFile` 경로가 맞는지 봅니다.
- **훅이 돌지 않습니다.** `git config --get core.hooksPath`가 `.githooks`인지 봅니다. Windows에서는 Git Bash에서 커밋합니다.
- **훅을 건너뛰고 싶습니다.** `git commit --no-verify`로 커밋해도 PR의 `build` 검사가 같은 위반으로 실패합니다. 이모지를 빠뜨리면 `commit-lint`도 실패합니다.
- **규칙을 바꾸고 싶습니다.** `config/checkstyle/checkstyle-rules.xml`을 고치는 PR을 올려 팀과 정합니다. 파일 단위 예외는 `checkstyle-suppressions.xml`에 적습니다.
