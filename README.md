# AION Photo Booth

졸업전시 부스의 갤럭시 탭 S7+(가로)용 온라인 포토부스입니다.

`photobooth` 브랜치는 앱 코드와 이력이 이어지지 않은 독립 브랜치입니다. **`main`·`develop`에 합치지 않습니다.**

## 배포 (GitHub Pages)

저장소 Settings → Pages → Build and deployment
- Source: `Deploy from a branch`
- Branch: `photobooth` / `/ (root)` → Save

주소: https://swu-capstone-aion.github.io/App/

이후 `photobooth` 브랜치에 올리면 자동으로 반영됩니다.

## 컴퓨터에서 실행

```bash
git clone -b photobooth --single-branch https://github.com/SWU-Capstone-AION/App.git photobooth
cd photobooth
python3 -m http.server 8000
```

브라우저에서 http://localhost:8000 을 엽니다. 카메라는 `https://` 또는 `localhost` 주소에서만 켜집니다.

## 태블릿 준비

1. Chrome으로 주소를 열고 [촬영하기]를 눌러 카메라 권한을 허용
2. Chrome 메뉴(⋮) → 홈 화면에 추가 → 홈 화면 아이콘으로 실행하면 주소창 없이 전체 화면
3. 사진을 한 번 저장해 갤러리 → 앨범 → Download에 보이는지 확인
4. 빠른 설정창에서 Quick Share, 블루투스, 와이파이 켜기

## 고치기

- 카운트다운 시간, 자동으로 첫 화면에 돌아가는 시간, 파일 이름: `app.js` 맨 위
- 프레임: `assets/frame-*.webp`(사진 칸이 투명한 2400x3600), `assets/thumb-*.webp`(첫 화면용). 사진 칸 위치는 `app.js`의 `SLOTS`

글꼴: Pretendard (SIL Open Font License, `assets/pretendard-LICENSE.txt`)
