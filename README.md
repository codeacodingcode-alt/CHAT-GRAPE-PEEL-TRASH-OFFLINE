# LocalMind AI

Galaxy S20+를 목표로 한 Kotlin/Jetpack Compose 기반의 완전 오프라인 MLC-LLM 채팅 앱입니다. 네트워크 권한과 외부 AI API는 사용하지 않습니다. 릴리스 APK에는 `Qwen2.5-1.5B-Instruct-q4f16_1-MLC` 가중치가 포함되며, 최초 실행 때 내부 앱 저장소로 풀린 뒤 Vulkan/MLC 런타임이 실행합니다.

## 포함 기능

- 한국어 Material 3 UI, 다크/라이트 전환, Room 기반 로컬 대화 기록
- MLC `MLCEngine.chat.completions.create(..., stream=true)` 토큰 스트리밍
- 중지(`abort`)와 마지막 답변 재생성, 2048 토큰 컨텍스트 및 최대 512 토큰 출력
- 메모리 관리를 위한 단일 엔진, 화면 종료 시 `unload`, Android 8.0(API 26)+ arm64-v8a

## APK 받기

GitHub에서 이 폴더를 새 저장소로 푸시한 뒤 **Actions → Android APK → Run workflow**를 누릅니다. 완료되면 Artifacts에서 APK를 내려받습니다. `v1.0.0`처럼 `v*` 태그를 푸시하면 같은 APK가 GitHub Releases에도 자동 배포됩니다. 스마트폰에서 APK 설치 허용 후 내려받은 APK를 설치하면 됩니다.

## 중요한 검증 상태

- CI는 공식 MLC Android 패키저를 실행해 네이티브 런타임과 모델 가중치를 만들도록 작성했습니다.
- 이 작업 공간에는 Android NDK, MLC 패키저, 모델 파일이 없으므로 APK 및 물리 S20+ 실행은 아직 검증되지 않았습니다.
- **Vulkan 요청:** 현재 공식 MLC-LLM Android `mlc4j` 바인딩은 `Device.opencl()`을 호출합니다. 따라서 이 프로젝트는 공식 SDK 경로를 유지하며 Vulkan 실행을 검증하거나 주장하지 않습니다. 공식 SDK가 Android Vulkan 바인딩을 제공하거나 해당 API를 문서화한 뒤에만 전환해야 합니다.
- MLC 공식 문서는 Adreno에서 `_1` 모델 형식이 최초 prefill 시 약 20–50초 UI 멈춤을 보일 수 있다고 명시합니다. 요청 모델이 `_1` 형식이므로 S20+에서는 이 위험을 남겨 둡니다. 발열·성능·Vulkan 드라이버 호환성은 실기기 검증이 필요합니다.

공식 참고: [MLC Android SDK](https://llm.mlc.ai/docs/deploy/android), [MLC-LLM 소스](https://github.com/mlc-ai/mlc-llm).

