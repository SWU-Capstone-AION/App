# AION 안드로이드 앱

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white) ![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white) ![CameraX](https://img.shields.io/badge/CameraX-3DDC84?style=flat-square&logo=android&logoColor=white) ![MediaPipe](https://img.shields.io/badge/MediaPipe-0097A7?style=flat-square&logo=mediapipe&logoColor=white) ![TensorFlow Lite](https://img.shields.io/badge/TensorFlow%20Lite-FF6F00?style=flat-square&logo=tensorflow&logoColor=white) ![Firebase](https://img.shields.io/badge/Firebase-DD2C00?style=flat-square&logo=firebase&logoColor=white) ![Retrofit](https://img.shields.io/badge/Retrofit-48B983?style=flat-square&logo=square&logoColor=white) ![Wear OS](https://img.shields.io/badge/Wear%20OS-4285F4?style=flat-square&logo=wearos&logoColor=white)

자폐스펙트럼장애(ASD) 아동의 상동행동을 태블릿 카메라로 감지하고, 교사 휴대폰으로 알려주는 안드로이드 앱입니다.

앱은 하나이고, 로그인한 계정에 따라 화면이 나뉩니다.

| | 교사용 | 아동용 |
|---|---|---|
| **기기** | 휴대폰 (세로) | 태블릿 (가로) |
| **하는 일** | 아동 상태 확인, 위험 · 도움 요청 알림, 리포트 | 상동행동 감지, 심호흡 가이드, 미니게임, 도움 요청 |

서비스를 만든 이유와 팀 소개는 [AION 조직 페이지](https://github.com/SWU-Capstone-AION)에 있습니다.

## 주요 화면

교사용 이미지는 디자인 시안을 바탕으로 했으며, 이름과 수치는 예시입니다.

### 교사용

| 홈 | 위험 알림 | 리포트 |
|:---:|:---:|:---:|
| <img src="docs/images/teacher-home.png" width="220" alt="교사용 홈 화면"> | <img src="docs/images/teacher-alert.png" width="220" alt="위험 알림 팝업"> | <img src="docs/images/teacher-report.png" width="220" alt="상세 리포트 화면"> |
| 담당 아동의 상태와 심박수를 봅니다. | 위험하거나 도움을 요청하면 팝업이 뜹니다. | 일간 · 주간 · 월간 기록을 봅니다. |

### 아동용

| 홈 | 심호흡 가이드 | 미니게임 |
|:---:|:---:|:---:|
| <img src="docs/images/kids-home.png" width="260" alt="아동용 홈 화면"> | <img src="docs/images/kids-breathing.png" width="260" alt="심호흡 가이드 화면"> | <img src="docs/images/kids-minigame.png" width="260" alt="잡초 뽑기 미니게임 화면"> |
| 미니게임을 시작하거나 도움을 요청합니다. | 풍선의 움직임을 보며 숨을 쉽니다. | 손을 움직여 잡초를 뽑고 칠판을 지웁니다. |

## 상동행동 감지 방식

```mermaid
flowchart TD
    A[태블릿 카메라] --> B[MediaPipe<br>몸 · 손 관절 좌표]
    B --> C[규칙모델<br>행동 17가지의 반복 확인]
    B --> D[학습모델<br>TensorFlow Lite]
    C --> E[두 점수를 합치기]
    D --> E
    E --> F[반복이 이어진 시간 확인]
    W[갤럭시 워치 심박수] --> G
    F --> G[서버로 전송]
    G --> H[교사 휴대폰 알림]
```

1. **관절 좌표 얻기**: 카메라 화면에서 몸 관절 33개와 양손 관절 21개씩을 찾습니다.
2. **두 모델로 확인하기**: 0.5초마다 최근 2초의 움직임을 봅니다.
   - **규칙모델**은 팔 퍼덕이기, 몸 흔들기 등 17가지 행동이 일정하게 반복되는지 따로 계산합니다.
   - **학습모델**은 관절의 움직임을 보고 상동행동일 가능성을 0~1 점수로 냅니다.
3. **점수 합치기**: 두 점수를 합친 값이 기준을 넘은 채로 이어지면 상동행동으로 판단합니다. 잠깐 움직인 것과 구분하기 위해서입니다.
4. **서버로 보내기**: 점수, 움직인 부위, 행동 종류, 심박수를 보냅니다. **카메라 영상은 보내지 않습니다.**
5. **알리기**: 서버가 받은 점수로 안정 · 주의 · 위험 단계를 정합니다. 심박수가 있으면 평소보다 높은지도 함께 봅니다. 위험하면 교사 휴대폰으로 알림을 보냅니다.

화면을 터치하는 동작은 상동행동으로 잘못 보지 않도록 점수를 낮추고, 미니게임을 하는 동안에는 감지를 멈춥니다.

- 규칙모델이 바뀐 과정: [docs/RULE_MODEL_VERSIONS.md](docs/RULE_MODEL_VERSIONS.md)
- 워치 심박 측정과 전송: [watch-hr/README.md](watch-hr/README.md)

> AION은 교사의 관찰을 돕는 도구이며, 의료 진단을 하지 않습니다.

## 폴더 구조

```
App
├── app/src/main
│   ├── assets/              # 학습모델, MediaPipe 모델 파일
│   └── java/com/example/aion_app
│       ├── data/            # 로그인, 알림, 리포트 데이터와 서버 통신
│       ├── monitor/         # 상동행동 감지
│       │   ├── camera/      #   카메라 연결
│       │   ├── pose/        #   관절 좌표 추출
│       │   ├── rule/        #   규칙모델
│       │   ├── ml/          #   학습모델
│       │   └── net/         #   감지 결과 전송
│       ├── minigame/        # 잡초 뽑기, 칠판 지우기
│       ├── watch/           # 워치 심박수 수신, 심박 위험도 계산
│       ├── navigation/      # 화면 이동
│       └── ui/              # 화면, 공통 부품, 색상 · 글꼴
├── watch-hr/                # 갤럭시 워치 앱 (별도 프로젝트)
├── firebase/                # Firestore 보안 규칙 사본
├── tools/                   # 규칙모델 기준값 조정 도구
└── docs/                    # 규칙모델 버전 기록
```

## 실행 방법

**준비물**

- 최신 버전의 Android Studio
- Android 7.0 (API 24) 이상 기기. 감지 기능은 카메라가 필요해 실제 태블릿을 권장합니다.
- 인터넷 연결
- (선택) 심박수를 쓰려면 갤럭시 워치

**실행**

1. 저장소를 내려받습니다.

   ```bash
   git clone https://github.com/SWU-Capstone-AION/App.git
   ```

2. Android Studio에서 `App` 폴더를 열고 Gradle Sync가 끝날 때까지 기다립니다.
3. 기기를 연결하고 `app`을 실행합니다.
4. 교사용 기기에서는 **알림**, 아동용 기기에서는 **카메라** 권한을 허용합니다.
5. 교사용 계정과 아동용 계정을 만든 뒤, 교사용 앱에서 아동을 등록합니다.

서버를 따로 설정하지 않아도 배포된 서버에 연결됩니다. 다른 서버를 쓰려면 `local.properties`에 주소를 적습니다.

```properties
aion.server.url=https://서버주소
```

서버를 오래 쓰지 않았다면 첫 연결에 1분 정도 걸릴 수 있습니다.

## 협업 방식

**브랜치**

| 브랜치 | 용도 |
|---|---|
| `main` | 최종 · 시연용 |
| `develop` | 작업을 모으는 곳 |
| `function/기능이름/작업자` | 새 기능 |
| `alter/날짜+작업내용/작업자` | 디자인 · 화면 수정 |

`develop`에서 브랜치를 만들어 작업하고, PR로 다시 `develop`에 합칩니다.

**커밋 메시지**

| 접두어 | 용도 |
|---|---|
| `feat` | 기능 추가 |
| `fix` | 오류 수정 |
| `design` | 화면 디자인 수정 |
| `refactor` | 코드 정리 |
| `docs` | 문서 수정 |
| `chore` | 설정 등 기타 작업 |
