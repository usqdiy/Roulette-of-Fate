import subprocess, time, re, os, collections, xml.etree.ElementTree as ET
PKG='com.usqdiy.fateroulette'; OUT='out'
def sh(c,t=90): return subprocess.run(['adb','shell',c],capture_output=True,text=True,timeout=t).stdout
def shot(n): open(f'{OUT}/{n}.png','wb').write(subprocess.run(['adb','exec-out','screencap -p'],capture_output=True).stdout); print('shot',n,flush=True)
def nodes():
    for _ in range(6):
        sh('rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml')
        x=sh('cat /sdcard/u.xml')
        try: return [n.attrib for n in ET.fromstring(x[x.index('<'):]).iter('node')]
        except Exception: time.sleep(.6)
    return []
def texts(): return [n['text'] for n in nodes() if n['text']]
def center(b): a=list(map(int,re.findall(r'\d+',b))); return (a[0]+a[2])//2,(a[1]+a[3])//2
def find(t,exact=True,ns=None):
    for n in (ns or nodes()):
        for k in('text','content-desc'):
            if (n[k]==t if exact else t in n[k]): return center(n['bounds'])
def tap(t,exact=True,wait=.8,tries=5):
    for _ in range(tries):
        c=find(t,exact)
        if c: sh(f'input tap {c[0]} {c[1]}'); time.sleep(wait); return c
        time.sleep(.7)
    print('NOT FOUND',t,texts(),flush=True); shot('missing_'+str(int(time.time()))); return None
def scroll_to(t,n=8):
    for _ in range(n):
        if find(t): return True
        sh('input swipe 500 1700 500 900 300'); time.sleep(.6)
    print('no scroll',t)
def launch(): sh(f'am start -W -n {PKG}/com.example.MainActivity'); time.sleep(2)
def check(n,ok): print(('PASS ' if ok else 'FAIL ')+n,flush=True)
CONF={'확인','다시 돌리기'}
def wait_card(t=14):
    e=time.time()+t
    while time.time()<e:
        x=texts()
        if CONF&set(x): return x
        time.sleep(.3)
    return texts()
subprocess.run(['adb','install','-r','app/build/outputs/apk/release/app-release.apk'])
print(sh('wm size'), sh(f'dumpsys package {PKG} | grep -E "permission|versionName"'))
launch(); shot('01_home')
tap('새 게임'); shot('02_players'); tap('다음'); shot('03_slices')
tap('칸 추가'); shot('04_slice_editor'); tap('점수 뺏기'); shot('04b_steal'); tap('취소')
tap('세트 불러오기'); shot('05_sets'); tap('벌칙 룰렛')
tap('저장하고 시작'); time.sleep(1); shot('06_game')
start=find('시작')
print('start',start,'keepscreen', 'KEEP_SCREEN_ON' in sh('dumpsys window | grep -A40 com.usqdiy.fateroulette/'))
sh(f'input tap {start[0]} {start[1]}'); time.sleep(1.0); shot('07_spin'); time.sleep(5.0); shot('08_draw')
x=wait_card(); print(x); shot('09_result')
# kill with result pending -> must be restored
before=[t for t in x]
sh(f'am force-stop {PKG}'); launch(); tap('이어하기'); time.sleep(1); after=texts(); shot('10_restored')
check('결과 복구', CONF&set(after) and set(before[:4])<=set(after)); print(after)
def finish():
    """결과 카드를 끝까지 처리하고 (당첨자들, 칸종류문구) 반환"""
    for _ in range(4):
        x=wait_card()
        if '다시 돌리기' in x: tap('다시 돌리기'); continue
        if '누구의 점수를 뺏을까요?' in x:
            vic=x[x.index('누구의 점수를 뺏을까요?')+1:]
            v=next(t for t in vic if t.startswith('플레이어')); 
            if not os.path.exists(OUT+'/steal_card.png'): shot('steal_card')
            tap(v)
        if '꽝!' in x: w=['꽝']
        elif '전원 당첨!' in x: w=['전원']
        else: w=[x[x.index('당첨자')+1]]
        for a in('전원','꽝'):
            if a in w and not os.path.exists(f'{OUT}/card_{a}.png'): shot('card_'+a)
        if ' · ' in w[0] and not os.path.exists(OUT+'/card_two.png'): shot('card_two')
        tap('확인'); return w[0]
print('first',finish()); shot('11_after')
# kill mid spin
start=find('시작'); sh(f'input tap {start[0]} {start[1]}'); time.sleep(1.5); sh(f'am force-stop {PKG}'); launch(); tap('이어하기'); time.sleep(1)
check('회전 중 종료 복구', bool(CONF&set(texts()))); finish()
# ranking and back: wheel must not respin
tap('순위'); shot('12_rank'); tap('라운드 기록'); shot('13_history'); n=len([t for t in texts() if re.match(r'R\d+$',t)]); check('라운드 기록 2건 (중복 지급 없음)', n==2); print(n)
tap('뒤로'); time.sleep(.6); check('돌아와도 다시 돌지 않음', '시작' in texts())
# fast mode
sh('settings put global animator_duration_scale 0')
size=list(map(int,re.findall(r'(\d+)x(\d+)',sh('wm size'))[-1]))
def rounds(corner,k):
    c=collections.Counter()
    for _ in range(k):
        s=find('시작')
        if not s: print('no start',texts()); shot('nostart'); break
        pre=f'input tap {corner[0]} {corner[1]}; ' if corner else ''
        sh(pre+f'input tap {s[0]} {s[1]}'); time.sleep(.9); c[finish()]+=1
    return c
L=(60,size[1]-130); R=(size[0]-60,size[1]-130)
d=rounds(L,5); print('dealer',d); check('딜러: 1번 미당첨', not any('플레이어 1' in k or k=='전원' for k in d))
n=rounds(None,5); print('normal',n); 
# secret screen via 3s hold
tap('뒤로'); time.sleep(.5); logo=find('운명의 룰렛 로고'); sh(f'input swipe {logo[0]} {logo[1]} {logo[0]} {logo[1]} 3500'); time.sleep(1)
x=texts(); check('비밀 설정 열림','딜러 설정' in x); print(x)
c=[n for n in nodes() if n['text']=='3번 플레이어 3']; 
if c: p=center(c[-1]['bounds']); sh(f'input tap {p[0]} {p[1]}'); time.sleep(.5)
sh('input keyevent HOME'); time.sleep(1.5); launch(); time.sleep(.5); check('나갔다 오면 비밀 설정 닫힘','딜러 설정' not in texts()); 
tap('이어하기'); t=rounds(R,3); print('trick',t); check('트릭: 3번만', set(t)=={'플레이어 3'})
# 두 손가락: 모서리를 3초 이상 누른 채 시작
def mt():
    subprocess.run(['adb','root']); time.sleep(3); subprocess.run(['adb','wait-for-device'])
    print(sh('ls /dev/input; getevent -pl | grep -E "add device|name|ABS_MT_POSITION" | head -30'))
    dev=None; name=None
    for l in sh('getevent -pl').splitlines():
        if l.startswith('add device'): cur=l.split(': ')[1].strip()
        if 'name:' in l and re.search(r'multi_touch_1"|multi_touch"',l): dev=cur
    return dev
dev=mt(); print('dev',dev)
def hold_spin(corner):
    s=find('시작'); f=lambda p:(p[0]*32767//size[0],p[1]*32767//size[1]); a=f(corner); b=f(s)
    e=lambda *v:'; '.join(f'sendevent {dev} {x}' for x in v)
    down=e('3 47 0','3 57 10',f'3 53 {a[0]}',f'3 54 {a[1]}','3 58 100','0 0 0')
    tp=e('3 47 1','3 57 11',f'3 53 {b[0]}',f'3 54 {b[1]}','3 58 100','0 0 0')+'; sleep 0.08; '+e('3 47 1','3 57 4294967295','0 0 0')
    up=e('3 47 0','3 57 4294967295','0 0 0')
    sh(f'{down}; sleep 3; {tp}; sleep 0.3; {up}'); time.sleep(.9); return finish()
if dev:
    h=[hold_spin(R) for _ in range(6)]; print('hold trick',h); check('누른 채 시작: 지목 대상만', set(h)=={'플레이어 3'})
    h=[hold_spin(L) for _ in range(6)]; print('hold dealer',h); check('누른 채 시작: 1번 제외', not any('플레이어 1' in k or k=='전원' for k in h))
# rest
tap('참가자 · 상점'); shot('14_shop'); a=[n for n in nodes() if n['text']=='참여 중']; 
p=center(a[0]['bounds']); sh(f'input tap {p[0]} {p[1]}'); time.sleep(.8); shot('15_rest'); check('쉬기 표시','잠시 쉬는 중' in texts()); sh('input keyevent BACK'); time.sleep(1)
r=rounds(None,3); print('rest',r); check('쉬는 사람 제외', not any('플레이어 1' in k for k in r))
# sets save in editor
tap('룰렛 편집'); tap('세트로 저장'); sh('input tap 500 1100'); time.sleep(.5); sh('input text myset'); time.sleep(.8); shot('16_saveset'); tap('저장'); time.sleep(.5)
tap('세트 불러오기'); check('세트 저장','myset' in texts()); shot('17_sets'); tap('닫기'); tap('뒤로')
# settings: end condition
tap('뒤로'); tap('설정'); shot('18_settings'); scroll_to('종료 조건 사용'); tap('종료 조건 사용'); time.sleep(.5); scroll_to('정한 라운드를 채우면 종료'); tap('정한 라운드를 채우면 종료'); time.sleep(.5); shot('19_end')
scroll_to('꼴찌 상 이름'); shot('20_award_settings'); tap('뒤로'); tap('이어하기'); time.sleep(1); check('종료되면 시상식 버튼','시상식' in texts()); shot('21_finished')
sh('settings put global animator_duration_scale 1'); sh(f'am force-stop {PKG}'); launch(); tap('이어하기'); tap('시상식',wait=2.2); shot('22_award_reveal'); time.sleep(3); shot('23_award'); print(texts())
tap('계속하기'); time.sleep(.6); check('계속하기','시작' in texts())
# 100 slices + small screen + big font
tap('룰렛 편집'); tap('일괄 붙여넣기'); sh('input tap 500 1200'); time.sleep(.6)
for k in range(9): sh('; '.join(f'input text item{k*10+j},10,5; input keyevent 66' for j in range(10)))
shot('24_bulk'); tap('목록에 추가'); shot('25_100list'); tap('저장'); time.sleep(1); shot('26_100game')
s0=find('시작'); sh(f'input tap {s0[0]} {s0[1]}'); time.sleep(1.2); shot('27_100spin'); time.sleep(5.2); shot('28_draw'); x=wait_card(); print(x); shot('29_100result'); ban=[t for t in x]; w=finish(); t=texts(); print('banner',t); 
sh('settings put system font_scale 1.5'); sh('wm size 1080x1920; wm density 480'); time.sleep(3); sh(f'am force-stop {PKG}'); launch(); shot('30_small_home'); tap('이어하기'); time.sleep(1); shot('31_small_game')
s=find('시작'); sh('settings put global animator_duration_scale 0'); sh(f'input tap {s[0]} {s[1]}'); wait_card(); shot('32_small_card'); finish(); tap('뒤로'); tap('새 게임'); shot('33_small_players')
print('crashes:', sh('logcat -d -b crash | tail -40'))
