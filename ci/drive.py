import subprocess, time, re, os, collections, traceback, xml.etree.ElementTree as ET
PKG='com.usqdiy.fateroulette'; OUT='out'; NEW='app/build/outputs/apk/release/app-release.apk'
def sh(c,t=90): return subprocess.run(['adb','shell',c],capture_output=True,text=True,timeout=t).stdout
def shot(n): open(f'{OUT}/{n}.png','wb').write(subprocess.run(['adb','exec-out','screencap -p'],capture_output=True).stdout); print('shot',n,flush=True)
def nodes():
    for _ in range(6):
        sh('rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml'); x=sh('cat /sdcard/u.xml')
        try: return [n.attrib for n in ET.fromstring(x[x.index('<'):]).iter('node')]
        except Exception: time.sleep(.6)
    return []
def texts(): return [n['text'] for n in nodes() if n['text']]
def center(b): a=list(map(int,re.findall(r'\d+',b))); return (a[0]+a[2])//2,(a[1]+a[3])//2
def find(t,last=False):
    m=[n for n in nodes() if t in (n['text'],n['content-desc'])]
    return center((m[-1] if last else m[0])['bounds']) if m else None
def tap(t,wait=.9,tries=4,last=False):
    for _ in range(tries):
        c=find(t,last)
        if c: sh(f'input tap {c[0]} {c[1]}'); time.sleep(wait); return c
        time.sleep(.6)
    print('NOT FOUND',t,texts(),flush=True); shot('missing_'+t.replace(' ','_')); return None
def scroll_to(t,n=9):
    for _ in range(n):
        if find(t): return True
        sh('input swipe 500 1700 500 900 300'); time.sleep(.6)
    print('no scroll',t); return False
def launch(): sh(f'am start -W -n {PKG}/com.example.MainActivity'); time.sleep(2)
def kill(): sh(f'am force-stop {PKG}')
def check(n,ok): print(('PASS ' if ok else 'FAIL ')+n,flush=True)
DONE={'확인','다시 돌리기','벌칙 완료'}
def card(t=14):
    e=time.time()+t
    while time.time()<e:
        x=texts()
        if DONE&set(x): return x
        time.sleep(.3)
    return texts()
def spin(corner=None):
    s=find('시작')
    if not s: print('no start',texts()); shot('nostart'); return
    pre=f'input tap {corner[0]} {corner[1]}; ' if corner else ''
    sh(pre+f'input tap {s[0]} {s[1]}')
def finish(refuse=False):
    for _ in range(5):
        x=card()
        if '다시 돌리기' in x:
            if not os.path.exists(OUT+'/r_respin.png'): shot('r_respin')
            tap('다시 돌리기'); continue
        kind='steal' if '누구의 점수를 뺏을까요?' in x else 'all' if '전원 당첨!' in x else 'blank' if '꽝!' in x else 'one'
        if not os.path.exists(f'{OUT}/r_{kind}.png'): shot('r_'+kind)
        names=[t for t in x if re.match(r'플레이어 \d$',t)]
        if kind=='steal':
            v=x[x.index('누구의 점수를 뺏을까요?')+1]
            if not refuse: tap(v,last=True)
        w='전원' if kind=='all' else '꽝' if kind=='blank' else names[0] if names else '?'
        if refuse and '거부' in x:
            tap('거부')
            if not os.path.exists(f'{OUT}/refuse_{kind}.png'): shot('refuse_'+kind)
            if kind=='all': tap('플레이어 2',last=True)
            tap('벌칙 받기',wait=1.4); y=texts(); check('벌칙 화면 '+kind,'벌칙 완료' in y); print(y)
            if not os.path.exists(f'{OUT}/penalty_{kind}.png'): shot('penalty_'+kind)
            return 'REFUSED',y
        tap('확인'); return w,x
    return '?',[]
def main():
    subprocess.run(['adb','install','-r','old.apk']); sh('settings put secure stylus_handwriting_enabled 0; settings put global stylus_handwriting_enabled 0; cmd uimode night no')
    launch(); tap('새 게임'); tap('다음'); tap('저장하고 시작'); s=find('시작'); sh(f'input tap {s[0]} {s[1]}'); x=card()
    if '누구의 점수를 뺏을까요?' in x: tap([t for t in x if t.startswith('플레이어')][-1])
    if '다시 돌리기' not in x: tap('확인'); s=find('시작'); sh(f'input tap {s[0]} {s[1]}')
    time.sleep(1.5); kill()
    print(subprocess.run(['adb','install','-r',NEW],capture_output=True,text=True).stdout)
    launch(); shot('00_upgraded_home'); x=texts(); print(x); check('업데이트 후 저장 게임 유지','이어하기' in x)
    tap('이어하기'); x=texts(); print(x); shot('00_upgraded_game'); check('업데이트 후 진행 라운드 복구',bool(DONE&set(x))); finish()
    tap('순위'); tap('라운드 기록'); shot('00_upgraded_history'); tap('초기화'); tap('초기화',last=True); time.sleep(1)
    shot('01_home'); tap('새 게임'); shot('02_players'); tap('다음'); shot('03_slices')
    tap('성대모사 10초'); time.sleep(.5); shot('04_editor'); tap('완료')
    tap('여러 줄 추가'); e=[n for n in nodes() if n['class']=='android.widget.EditText'][-1]; p=center(e['bounds']); sh(f'input tap {p[0]} {p[1]}'); time.sleep(.8)
    sh('; '.join(f'input text {t}; input keyevent 66' for t in ['coffee','song','dance'])); time.sleep(.5); shot('05_bulk'); tap('3개 추가'); x=texts(); sh('input swipe 500 1700 500 500 200'); time.sleep(.8); x+=texts(); check('내용만 일괄 추가',{'coffee','song','dance'}<=set(x)); shot('06_after_bulk')
    tap('dance'); e=[n for n in nodes() if n['class']=='android.widget.EditText'][1]; p=center(e['bounds']); sh(f'input tap {p[0]} {p[1]}'); time.sleep(.6)
    for _ in range(12): sh('input text '+('long%sdescription%s'*24)); sh('input keyevent 66')
    time.sleep(.6); shot('07_long_detail'); sh('input keyevent 111'); time.sleep(.6); tap('완료')
    if '다음' not in texts(): sh('input keyevent 4'); time.sleep(.8)
    tap('다음'); shot('08_penalties'); tap('벌칙 추가'); time.sleep(.6); shot('09_penalty_editor'); sh('input keyevent 4'); time.sleep(.5)
    if '저장하고 시작' not in texts(): sh('input keyevent 4'); time.sleep(.8)
    tap('저장하고 시작'); time.sleep(1); shot('10_game')
    spin(); time.sleep(1.1); shot('11_spin'); time.sleep(5); shot('12_draw'); finish(); time.sleep(.8); shot('13_tinted')
    w,y=None,[]
    for i in range(8):
        spin(); w,y=finish(True)
        if w=='REFUSED': break
    if w=='REFUSED':
        kill(); launch(); tap('이어하기'); z=texts(); check('벌칙 중 종료 복구','벌칙 완료' in z and y[1]==z[1]); tap('벌칙 완료'); tap('순위'); tap('라운드 기록'); time.sleep(.4); shot('14_history'); check('거부 기록',any('거부, 벌칙' in t for t in texts())); tap('점수'); shot('15_rank'); tap('뒤로')
    sh('settings put global animator_duration_scale 0')
    size=list(map(int,re.findall(r'(\d+)x(\d+)',sh('wm size'))[-1])); L=(60,size[1]-130)
    c=collections.Counter()
    for i in range(3): spin(L); c[finish()[0]]+=1
    print('dealer',c); check('딜러: 1번 미당첨','플레이어 1' not in c and '전원' not in c)
    got=set()
    for i in range(5):
        spin(); w,y=finish(i%3==0); got.add(w)
        if w=='REFUSED': tap('벌칙 완료')
    print(got)
    tap('참가자'); shot('16_players_sheet'); sh('input keyevent 4'); time.sleep(.8); tap('룰렛 세트'); shot('17_sets'); tap('점심 메뉴'); time.sleep(1); shot('18_lunch')
    tap('뒤로'); time.sleep(.5); shot('19_home_saved'); l=find('운명의 룰렛 로고'); l=(min(l[0],size[0]-200),l[1]); sh(f'input swipe {l[0]} {l[1]} {l[0]} {l[1]} 3500'); time.sleep(1); check('비밀 설정',('딜러 설정' in texts())); tap('뒤로')
    tap('설정'); shot('20_settings'); scroll_to('종료 조건 사용'); tap('종료 조건 사용'); scroll_to('정한 라운드를 채우면 종료'); tap('정한 라운드를 채우면 종료'); shot('21_settings2'); tap('뒤로')
    sh('settings put global animator_duration_scale 1'); kill(); launch(); tap('이어하기'); time.sleep(1); tap('시상식',wait=4.5); shot('22_award'); print(texts()); tap('계속하기'); check('계속하기','시작' in texts())
    # 긴 설명이 결과 화면에서 끝까지 보이는지
    sh('settings put global animator_duration_scale 0'); tap('룰렛 세트'); tap('기본 8칸'); time.sleep(1)
    for i in range(12):
        spin(); x=card()
        if '성대모사 10초' in x: check('결과에 상세 설명 표시',any('한 명이라도 맞히면' in t for t in x)); shot('23_detail_result'); finish(); break
        finish()
    sh('settings put global animator_duration_scale 1')
    # dark
    sh('cmd uimode night yes'); time.sleep(2); kill(); launch(); shot('30_dark_home'); tap('이어하기'); time.sleep(1); shot('31_dark_game'); spin(); card(); time.sleep(.8); shot('32_dark_result'); finish(); tap('룰렛 편집'); shot('33_dark_slices'); tap('뒤로'); tap('참가자'); shot('34_dark_players'); sh('input keyevent 4'); time.sleep(.6)
    # small + large font, light
    sh('cmd uimode night no; settings put system font_scale 1.4; wm size 1080x1920; wm density 480'); time.sleep(3); kill(); launch(); shot('40_small_home'); tap('이어하기'); time.sleep(1); shot('41_small_game'); spin(); card(); time.sleep(.8); shot('42_small_result'); finish()
    # icon
    sh('wm size reset; wm density reset; settings put system font_scale 1.0'); time.sleep(2); sh('input keyevent 3'); time.sleep(1); sh('input swipe 540 1900 540 600 200'); time.sleep(1.5); shot('50_launcher')
try: main()
except Exception: traceback.print_exc(); shot('error')
print('crashes:', sh('logcat -d -b crash | tail -40'))
