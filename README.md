# LMBridge Sample

[LMBridge](https://github.com/r00tIsRoot/LMBridge) 라이브러리를 **Maven 의존성으로** 가져와
온디바이스 LLM 추론을 시연하는 최소 안드로이드 앱입니다.

## 무엇을 보여주나

- GitHub Pages Maven 저장소에서 `com.isroot:lmbridge:0.4.0` 의존성 해석(Gradle 메타데이터가 `lmbridge-android`를 고름)
- 모델 다운로드(진행률 · 무결성 검증) → 엔진 초기화 → **스트리밍 대화**
- `LMBridgeClient` / `Chat` / `GenerationChunk` / `ModelDownloadManager` 실사용
- **대화 저장(Room)** — 앱을 다시 켜도 채팅방·대화가 남고, `ChatConfig.history`로 모델 문맥까지 복원

## 라이브러리 연동 지점

두 곳만 보면 됩니다.

`settings.gradle.kts` — 저장소 등록:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://r00tisroot.github.io/packages/") }
    }
}
```

`app/build.gradle.kts` — 의존성 추가:

```kotlin
dependencies {
    implementation("com.isroot:lmbridge:0.4.0")
}
```

> LMBridge 0.4.0은 litertlm 0.18(kotlin-stdlib 2.4)에 의존하므로 **앱의 Kotlin 플러그인이 2.4 이상**
> 이어야 합니다. 이 샘플은 Kotlin·Compose 컴파일러 플러그인 2.4.21을 사용합니다.

litertlm·coroutines 등 라이브러리 런타임 의존성은 AAR + Gradle Module Metadata를 통해
자동으로 따라옵니다.

## 실행

1. Android Studio로 이 디렉터리를 열거나, CLI로 빌드:

   ```bash
   ./gradlew :app:assembleDebug
   ```

2. 기기/에뮬레이터에 설치 후 실행 → **모델 다운로드**(약 584MB, `Gemma3-1B-IT`).
   기본 모델은 HuggingFace **게이트(제한) 모델**이라 **HF Access Token**이 필요합니다
   (① 모델 페이지에서 라이선스 동의 → ② 읽기 권한 토큰 `hf_…` 발급 → 앱에 입력).

3. 다운로드·초기화가 끝나면 채팅으로 스트리밍 응답을 확인합니다.

### "초기화 실패: Backend unavailable: CPU"의 진짜 원인 (해결됨)

증상은 백엔드 문제처럼 보이지만 실제 원인은 **라이브러리 버그**였습니다. 배포본 0.2.0은
MTP(**speculative decoding**)를 **항상 켜둔 채** 엔진을 생성하는데, 카탈로그의 일반
`.litertlm` 모델(Gemma3-1B·Qwen2.5·DeepSeek **모두**)은 MTP용 `embedding_lookup`
테이블을 포함하지 않습니다. 그래서 네이티브 초기화가
`embedding_lookup == nullptr` (RET_CHECK)로 실패하고, 어댑터가 이를 뭉뚱그려
`Backend unavailable: CPU`로 표기했습니다. **모델 선택과 무관한** 문제였습니다.

**해결:** 라이브러리에서 speculative decoding을 **기본 off**로 바꾸고, 필요 시에만 켜도록
`LMBridgeClient.Builder.setEnableSpeculativeDecoding(true)`를 추가했습니다(0.2.1).

### 공개(비게이트) 모델로 바꾸려면

기본 모델 Gemma3-1B는 게이트 모델이라 토큰이 필요합니다. 토큰 없이 바로 받는 공개 모델
(예: `Qwen2.5-1.5B-Instruct`)로 바꾸려면 `ChatViewModel`에서 두 값만 교체하면 됩니다
(게이트가 아니므로 토큰 입력 UI는 자동으로 숨겨집니다).

```kotlin
private val model = ModelCatalog.QWEN2_5_1_5B_INSTRUCT // ~1.6GB, 공개
private val modelIsGated = false
```

## 구성

| 파일 | 역할 |
|------|------|
| `ChatViewModel.kt` | 다운로드 → 초기화 → 대화 → 해제 전 과정 |
| `MainActivity.kt` | 화면 조립(모델 선택 · 다운로드 · 채팅). `:core:ui` 컴포넌트에 상태와 콜백을 연결 |
| `data/` | 대화 저장소 — `ChatDatabase`(Room) · `ChatDao` · `ChatStore`(쓰기 직렬화 큐) |
| `app/schemas/` | Room 스키마 JSON(마이그레이션 검토용, 버전 관리 대상) |
| `core/ui/` | UI 정책 모듈 — 테마·토큰(`Spacing`·`Radius`·`ChatDimens`)과 공용 컴포넌트 |

## UI 정책 (`:core:ui`)

화면은 수치나 색을 직접 쓰지 않고 `:core:ui`의 토큰과 컴포넌트를 조립합니다. 컴포넌트는 앱의
ViewModel·도메인 타입을 모르고 원시 값과 콜백만 받습니다.

- **메시지**: 사용자 메시지만 오른쪽 말풍선(`UserMessageBubble`). 모델 답변은 말풍선 없이 폭 전체를
  쓰는 문서형(`AssistantMessage`)이며, 마크다운(굵게·기울임·인라인 코드·목록·제목·코드 블록)을 렌더링합니다.
- **생각(thinking)**: `ThinkingBlock`. 답이 나오기 전까지만 펼치고, 이후에는 접어 둡니다.
- **생성 중**: 첫 토큰 전에는 점 세 개 애니메이션(`TypingIndicator`)을 보여 주고, 전송 버튼은 중지 버튼으로 바뀝니다.
  입력은 막지 않아 다음 메시지를 미리 쓸 수 있습니다.
- **입력창**: `ChatComposer`. 알약형 면 하나에 첨부 메뉴(+) · 여러 줄 입력 · 전송/중지를 담고, 키보드와 함께 올라갑니다.
- **빈 대화**: `ChatEmptyState`. 인사 문구와 바로 보낼 수 있는 제안 카드.
- **드로어**: 새 대화 · 최근 대화 목록 · 현재 모델 카드(`DrawerNewChatButton`·`DrawerRoomItem`·`DrawerModelCard`).
  드로어가 열린 상태에서 뒤로 가기를 누르면 드로어가 닫힙니다.

## 모델 선택

- 모델 목록은 받아 둔 모델을 "설치된 모델"로 위에 따로 모아 보여줍니다.
- 앱을 다시 실행하면 지난번에 마지막으로 로드에 성공한 모델을 자동으로 엽니다(SharedPreferences에 저장).
  로드에 실패한 모델은 자동으로 열지 않습니다.
- 자동 로드 도중 앱이 죽으면(네이티브 크래시 등) 다음 실행에서는 자동 로드를 건너뛰고 목록을 보여줍니다.
  같은 모델로 크래시가 반복되는 것을 막기 위함입니다.

## 채팅방 세션

- litertlm 0.18부터 한 엔진에서 대화 세션을 여러 개 동시에 열 수 있어, 채팅방마다 세션을 열어 둡니다.
  방을 오가도 KV 캐시가 유지되어 다시 prefill하지 않습니다.
- 열린 세션 수는 기기 RAM에 따라 제한합니다(5GB 미만 2개 · 9GB 미만 3개 · 그 이상 4개). 넘치면 가장
  오래 안 쓴 방의 세션을 닫고, 그 방을 다시 열 때 대화 기록을 히스토리로 주입해 복원합니다.

## 백엔드 폴백

- 멀티모달 모델은 GPU, 텍스트 모델은 CPU로 엔진을 초기화합니다. GPU 초기화가 `LMBridgeError.BackendUnavailable`로
  실패하면 CPU로 한 번 다시 시도하고, 실제 백엔드를 드로어의 모델 이름 아래에 표시합니다(예: `CPU (GPU 실패)`).
- `LMBridgeError.InvalidModel`(파일 손상)은 백엔드를 바꿔도 실패하므로 재시도하지 않고 재다운로드를 안내합니다.
- CPU 추론 스레드 수는 `코어 수 - 2`(1~6)로 지정합니다. litertlm 기본값보다 prefill이 빠릅니다(SM-A426N 실측 약 1.6배).

## 대화 저장

- 채팅방(`conversations`)과 말풍선(`messages`)을 모델별로 Room에 저장합니다. 모델을 로드하면
  저장된 방을 읽어 오고, 마지막으로 쓰던 방을 엽니다. 방의 최근 20개 메시지는 세션 히스토리로
  주입돼 모델이 이전 대화를 기억합니다.
- 응답은 생성 시작 시 `STREAMING` 상태로 넣고, 스트리밍 중에는 0.5초 간격으로 묶어 갱신한 뒤
  완료(`COMPLETE`)·오류(`ERROR`)·중지(`INTERRUPTED`)로 확정합니다. 생성 도중 앱이 종료되면
  다음 실행에서 `INTERRUPTED`로 정리되어 "⏹ 중단됨"으로 표시됩니다.
- 모든 DB 작업은 `ChatStore`의 단일 큐로 직렬화되어 순서가 보장되며, 프로세스 수명 스코프에서
  실행되므로 화면이 사라지는 순간의 마지막 기록도 남습니다.
- 첨부 미디어(이미지·오디오 바이트)는 저장하지 않고, 말풍선의 첨부 요약 텍스트만 남깁니다.
- 샘플이므로 암호화(SQLCipher)·백업 제외 규칙은 적용하지 않았습니다(`allowBackup="true"`).

## 요구 사항

- Android **API 26+**
- Kotlin 2.4.21 · AGP 8.13.2 · Gradle 8.14.4 · KSP 2.3.12 · Room 2.8.5
- 모델 저장을 위한 충분한 저장공간(약 600MB+)
