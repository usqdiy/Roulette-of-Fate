import subprocess, time, re, os, collections, traceback, xml.etree.ElementTree as ET
PKG='com.usqdiy.fateroulette'; OUT='out'; NEW='app/build/outputs/apk/release/app-release.apk'
def sh(c,t=90): return subprocess.run(['adb','shell',c],capture_output=True,text=True,timeout=t).stdout
def shot(n): open(f'{OUT}/{n}.png','wb').write(subprocess.run(['adb','exec-out','screencap -p'],capture_output=True).stdout); print('shot',n,flush=True)
def nodes():
    for _ in range(6):
        sh('rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml'); x=sh('cat /sdcard/u.xml')
        try:
            r=[n.attrib for n in ET.fromstring(x[x.index('<'):]).iter('node')]
            w=[n for n in r if n['text']=='Wait']
            if w: c=center(w[0]['bounds']); sh(f'input tap {c[0]} {c[1]}'); time.sleep(1); continue
            return r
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
def row(i):
    m=[n for n in nodes() if n['resource-id'].endswith(i)]
    return None
def rowof(t):
    c=find(t); return c
def swipe_row(t,frac=.8):
    c=rowof(t); sh(f'input swipe 860 {c[1]} {int(860-900*frac)} {c[1]} 220'); time.sleep(.9)
def longp(t): c=find(t); sh(f'input swipe {c[0]} {c[1]} {c[0]} {c[1]} 900'); time.sleep(.7)
def order(names):
    ns=[n for n in nodes() if n['text'] in names]; return [n['text'] for n in sorted(ns,key=lambda n:center(n['bounds'])[1])]
def back(): sh('input keyevent 4'); time.sleep(.8)
def step(f):
    try: f()
    except Exception: traceback.print_exc(); shot('error_%d'%time.time())

sh('settings put global hide_error_dialogs 1'); time.sleep(20)
PARTS=["subprocess.run(['adb','install','-r','old.apk']); sh('cmd uimode night no')\nlaunch(); tap('새 게임'); tap('다음'); tap('다음'); tap('저장하고 시작'); time.sleep(1); spin(); finish()\nkill(); print(subprocess.run(['adb','install','-r',NEW],capture_output=True,text=True).stdout)\nlaunch(); x=texts(); check('1.0.2에서 업데이트 후 저장 게임 유지','이어하기' in x)\n", "\ntap('룰렛 세트'); shot('01_sets')\nswipe_row('점심 메뉴'); shot('02_swiped'); check('기본 세트 밀어서 삭제','점심 메뉴' not in texts()); tap('실행 취소'); check('실행 취소로 복구','점심 메뉴' in texts())\nlongp('벌칙 룰렛'); shot('03_set_select'); check('길게 눌러 선택','1개 선택' in texts()); tap('모임 룰렛'); check('눌러서 추가 선택','2개 선택' in texts()); tap('전체 선택'); check('전체 선택','4개 선택' in texts()); shot('04_set_all'); tap('선택 해제'); check('선택 해제','룰렛 세트' in texts())\ntap('점심 메뉴 이름 바꾸기'); e=[n for n in nodes() if n['class']=='android.widget.EditText'][0]; p=center(e['bounds']); sh(f'input tap {p[0]} {p[1]}'); time.sleep(.5); sh('input text 2'); time.sleep(.5); shot('05_rename'); tap('저장'); x=texts(); print(x); check('기본 세트 이름 바꾸기','점심 메뉴' not in x and any('2' in t and '점심' in t for t in x))\nlongp('기본 8칸'); tap('벌칙 룰렛'); tap('모임 룰렛'); tap('삭제'); time.sleep(.6); check('선택 삭제',not {'기본 8칸','벌칙 룰렛','모임 룰렛'}&set(texts())); kill(); launch(); tap('이어하기'); tap('룰렛 세트'); check('재시작 후에도 지워진 채',not {'기본 8칸','벌칙 룰렛','모임 룰렛'}&set(texts())); longp([t for t in texts() if '점심' in t][0]); tap('삭제'); time.sleep(.6); shot('06_sets_empty'); back()\n", "\ntap('룰렛 편집'); time.sleep(.5); shot('10_slices')\n\nok=0\nfor t in ['행운의 코인','점수 뺏기','노래 한 소절','전원 당첨']:\n    swipe_row(t); g=t not in texts(); tap('실행 취소'); ok+=g and t in texts()\nprint('swipe',ok); check('밀기 4번 연속',ok==4)\nswipe_row('보너스 대박',.25) ; check('살짝 밀면 안 지워짐','보너스 대박' in texts())\nswipe_row('보너스 대박'); check('칸 밀어서 삭제','보너스 대박' not in texts()); tap('실행 취소'); N=['간식 쏘기','보너스 대박','노래 한 소절','점수 뺏기']; o=order(N); check('칸 원래 자리로 복구',o==N); print(o)\nh=sorted([center(n['bounds']) for n in nodes() if n['content-desc']=='끌어서 순서 바꾸기'],key=lambda p:p[1]); print(h[:4])\nsh(f'input swipe {h[0][0]} {h[0][1]} {h[0][0]} {h[2][1]+40} 1500'); time.sleep(1); o=order(N); print(o); check('끌어서 순서 바꾸기',o==['보너스 대박','노래 한 소절','간식 쏘기','점수 뺏기']); shot('12_reordered')\nh=sorted([center(n['bounds']) for n in nodes() if n['content-desc']=='끌어서 순서 바꾸기'],key=lambda p:p[1]); sh(f'input swipe {h[0][0]} {h[0][1]} {h[0][0]} 2150 3500'); time.sleep(1.2); shot('13_drag_to_end'); x=texts(); print(x[-14:]); sh('input swipe 500 1700 500 700 200'); time.sleep(.8); x=texts(); print(order(['보너스 대박','한 번 더'])); check('끝까지 끌기',order(['보너스 대박','한 번 더'])[-1:]==['보너스 대박']); check('둘 다 보임','한 번 더' in x and '보너스 대박' in x)\nsh('input swipe 500 900 500 2000 200'); time.sleep(.8)\nlongp('노래 한 소절'); tap('간식 쏘기'); shot('14_slice_select'); tap('수정'); time.sleep(.4); e=[n for n in nodes() if n['class']=='android.widget.EditText'][0]; p=center(e['bounds']); sh(f'input tap {p[0]} {p[1]}'); time.sleep(.5); sh('input text 77'); time.sleep(.5); shot('15_change'); tap('적용'); x=texts(); check('한꺼번에 고치기',sum('점수 +77' in t for t in x)==2); print([t for t in x if '77' in t])\nlongp('노래 한 소절'); tap('복제'); check('복제',texts().count('노래 한 소절')==2); shot('16_dup')\ntap('뒤로'); shot('17_leave'); check('나가기 확인','고친 내용을 저장할까요?' in texts()); tap('취소'); \nback(); \nif '고친 내용을 저장할까요?' not in texts(): back()\ncheck('시스템 뒤로도 확인','고친 내용을 저장할까요?' in texts()) if '고친 내용을 저장할까요?' in texts() else print('back',texts())\ntap('저장 안 함'); check('저장 안 하고 나감','시작' in texts()); tap('룰렛 편집'); check('저장 안 함 반영',texts().count('노래 한 소절')==1)\nlongp('간식 쏘기'); tap('전체 선택'); tap('삭제'); time.sleep(.5); check('전부 지우면 저장 막힘','칸이 2개 이상 있어야 합니다' in texts()); tap('실행 취소'); check('전체 삭제 취소','간식 쏘기' in texts() and '칸이 2개 이상 있어야 합니다' not in texts()); tap('뒤로'); time.sleep(.5); x=texts(); check('되돌리면 나가기 확인 없음','시작' in x); \n", "\nfor _ in range(2): spin(); finish()\ntap('순위'); x=texts(); print(x); tap('뒤로'); tap('뒤로'); tap('설정'); tap('참가자'); shot('20_players'); swipe_row('플레이어 2'); shot('21_player_removed'); x=texts(); check('참가자 밀어서 빼기','플레이어 2' not in x and '플레이어 3' in x and '3명' in x); tap('저장'); time.sleep(.6); tap('뒤로'); tap('순위'); y=texts(); print(y); shot('22_rank'); tap('뒤로')\n", "tap('뒤로')\n\ntap('설정'); tap('벌칙'); swipe_row('스쿼트 15개'); check('벌칙 밀어서 삭제','스쿼트 15개' not in texts()); longp('엉덩이로 이름 쓰기'); tap('전체 선택'); shot('23_penalty_select'); tap('삭제'); time.sleep(.4); check('벌칙 비면 저장 막힘','벌칙이 하나는 있어야 합니다' in texts()); tap('실행 취소'); tap('벌칙 추가'); time.sleep(.8); check('새 벌칙 바로 열림','벌칙 이름' in texts()); shot('24_penalty_new'); back(); tap('저장'); tap('뒤로')\ntap('새 게임'); sh('input tap 600 1000'); time.sleep(.5); sh('input text kim'); time.sleep(.4); back(); time.sleep(.3)\nif '새 게임을 그만 만들까요?' not in texts(): tap('뒤로')\nshot('25_quit'); check('새 게임 그만두기 확인','새 게임을 그만 만들까요?' in texts()); tap('그만두기'); check('홈으로','이어하기' in texts())\nsh('settings put global animator_duration_scale 0'); tap('이어하기'); size=list(map(int,re.findall(r'(\\d+)x(\\d+)',sh('wm size'))[-1])); L=(60,size[1]-130); c=collections.Counter()\nfor i in range(8): spin(L); c[finish()[0]]+=1\nprint('dealer',c); check('딜러: 1번 미당첨','플레이어 1' not in c and '전원' not in c)\nsh('cmd uimode night yes'); time.sleep(2); tap('룰렛 편집'); longp('간식 쏘기'); shot('30_dark_select')\n"]
for i,code in enumerate(PARTS):
    try:
        if i: kill(); launch(); tap('이어하기'); time.sleep(.5)
        exec(code,globals())
    except Exception: traceback.print_exc(); shot('error_%d'%i)
print('crashes:', sh('logcat -d -b crash | tail -40'))
