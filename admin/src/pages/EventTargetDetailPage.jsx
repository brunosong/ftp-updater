// 이벤트를 보낼 곳 상세 화면. 주소는 #event-targets/번호
//   제목 오른쪽 : [설정 수정], [시험 보내기], [켜기] 또는 [끄기]
//   [기다리는 이벤트], [멈춘 이벤트] 탭 : 다시 보내기, 버리기   (components/UnsentEvents.jsx)
//   [보낸 이벤트] 탭                                            (components/SentEvents.jsx)
//   [설정] 탭      : 언제, 어디로, 어떤 모양으로                 (components/EventTargetSettings.jsx)
//   [변경 기록] 탭 : 이 보낼 곳의 기록만                         (components/EventTargetChanges.jsx)
// 지우기는 없습니다. 어디로 보냈는지 이력이 남아야 하기 때문입니다.
import { useEffect, useState } from 'react';
import { changeEventTargetEnabled, getEventTarget, getUnsentCounts, testEventTarget, updateEventTarget } from '../api.js';
import { formatDateTime, unsentCountText } from '../format.js';
import { findMenuItem } from '../menu.js';
import { useServerWork } from '../useServerWork.js';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import EventTargetChanges from '../components/EventTargetChanges.jsx';
import EventTargetForm from '../components/EventTargetForm.jsx';
import EventTargetSettings from '../components/EventTargetSettings.jsx';
import EventTargetStatus from '../components/EventTargetStatus.jsx';
import PageHeader from '../components/PageHeader.jsx';
import SentEvents from '../components/SentEvents.jsx';
import SummaryBox from '../components/SummaryBox.jsx';
import Tabs from '../components/Tabs.jsx';
import UnsentEvents from '../components/UnsentEvents.jsx';

const TABS = [
  { id: 'settings', label: '설정' },
  { id: 'waiting', label: '기다리는 이벤트' },
  { id: 'stopped', label: '멈춘 이벤트' },
  { id: 'sent', label: '보낸 이벤트' },
  { id: 'changes', label: '변경 기록' },
];

export default function EventTargetDetailPage({ targetId }) {
  const [target, setTarget] = useState(null); // null 이면 아직 불러오지 못함
  const [counts, setCounts] = useState({ waiting: 0, stopped: 0 });
  const [tab, setTab] = useState('settings');
  const [editing, setEditing] = useState(false);      // 설정 칸을 열었는지
  const [testResult, setTestResult] = useState(null); // 방금 한 시험 보내기의 결과 { succeeded, httpStatus, error }
  const [doneCount, setDoneCount] = useState(0);      // 바꾼 일의 수. 바뀌면 [변경 기록] 탭을 새로 그림
  const [question, setQuestion] = useState(null);     // 한 번 더 묻는 창 (ConfirmDialog.jsx)
  const { loading, errorMessage, run } = useServerWork();

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(load);
  }, []);

  /** 보낼 곳과 못 보낸 수를 불러옵니다. 못 보낸 수는 돌려주기도 합니다. */
  async function load() {
    setTarget(await getEventTarget(targetId));
    const newCounts = await getUnsentCounts(targetId);
    setCounts(newCounts);
    return newCounts;
  }

  /** 탭을 바꿀 때 위의 숫자도 새로 셉니다. 보고 있는 사이에도 워커가 계속 보내기 때문입니다. */
  function handleTab(newTab) {
    setTab(newTab);
    run(load);
  }

  function handleSave(settings) {
    run(async () => {
      setTarget(await updateEventTarget(targetId, settings, target.updatedAt));
      setEditing(false);
      setTestResult(null); // 앞의 시험은 바꾸기 전 설정으로 한 것이라 지움
      setDoneCount(doneCount + 1);
    });
  }

  function changeEnabled(enabled) {
    run(async () => {
      setTarget(await changeEventTargetEnabled(targetId, enabled));
      setCounts(await getUnsentCounts(targetId));
      setDoneCount(doneCount + 1);
    });
  }

  function askTest() {
    setQuestion({
      title: '시험 보내기',
      message: '받는 쪽에 실제로 요청이 한 번 갑니다. 파일 이름은 "시험 보내기.txt", 폴더는 "/시험" 입니다. 받는 쪽 담당자가 알고 있는지 확인하고 보내세요.',
      confirmLabel: '보내기',
      safe: true,
      onConfirm: () => {
        setTestResult(null);
        run(async () => {
          setTestResult(await testEventTarget(targetId));
          setDoneCount(doneCount + 1);
        });
      },
    });
  }

  /** 꺼 둔 동안에도 이벤트가 쌓이므로, 지금 몇 건인지 새로 세어 보고 묻습니다. */
  async function askEnable() {
    const newCounts = await load();
    let message = '지금부터 파일이 바뀌면 알립니다.';
    if (newCounts.waiting > 0) {
      message += ' 꺼 둔 동안 쌓인 ' + unsentCountText(newCounts.waiting) + '건도 함께 나갑니다. 보내고 싶지 않으면 취소하고 [기다리는 이벤트]에서 먼저 버리세요.';
    }
    setQuestion({ title: '켜기', message: message, confirmLabel: '켜기', safe: true, onConfirm: () => changeEnabled(true) });
  }

  function askDisable() {
    setQuestion({
      title: '끄기',
      message: '이제 보내지 않습니다. 그동안 생긴 이벤트는 쌓아 뒀다가 다시 켜면 보냅니다. 앞으로 쓰지 않을 곳이면 [설정 수정]에서 알릴 작업을 모두 빼세요. 그래야 더 쌓이지 않습니다.',
      confirmLabel: '끄기',
      onConfirm: () => changeEnabled(false),
    });
  }

  if (target === null) {
    return (
      <>
        <PageHeader menuItem={findMenuItem('event-targets')} />
        <p className={errorMessage ? 'error-message' : 'center-message'}>{errorMessage || '불러오는 중...'}</p>
      </>
    );
  }

  return (
    <>
      <PageHeader menuItem={findMenuItem('event-targets')} name={target.settings.name}>
        <button className="secondary-button" disabled={loading} onClick={() => setEditing(true)}>설정 수정</button>
        <button className="secondary-button" disabled={loading} onClick={askTest}>시험 보내기</button>
        {target.enabled
          ? <button className="danger-button" disabled={loading} onClick={askDisable}>끄기</button>
          : <button disabled={loading} onClick={() => run(askEnable)}>켜기</button>}
      </PageHeader>
      {errorMessage && !editing && <p className="error-message">{errorMessage}</p>}
      {testResult !== null && testResult.succeeded &&
        <p className="notice">시험 보내기 성공. 받는 쪽이 {testResult.httpStatus} 로 답했습니다.</p>}
      {testResult !== null && !testResult.succeeded &&
        <p className="error-message">시험 보내기 실패: {testResult.error}</p>}

      <SummaryBox rows={[
        { label: '상태', value: <EventTargetStatus enabled={target.enabled} /> },
        { label: '기다리는 이벤트', value: unsentCountText(counts.waiting) + '건' },
        { label: '멈춘 이벤트', value: unsentCountText(counts.stopped) + '건' },
        { label: '만든 시각', value: formatDateTime(target.createdAt) },
        { label: '마지막으로 바꾼 시각', value: formatDateTime(target.updatedAt) },
      ]} />

      <Tabs tabs={TABS} current={tab} onChange={handleTab} />

      {tab === 'settings' && <EventTargetSettings settings={target.settings} />}
      {tab === 'waiting' && <UnsentEvents key="waiting" targetId={targetId} kind="WAITING" onChanged={() => run(load)} />}
      {tab === 'stopped' && <UnsentEvents key="stopped" targetId={targetId} kind="STOPPED" onChanged={() => run(load)} />}
      {tab === 'sent' && <SentEvents targetId={targetId} />}
      {tab === 'changes' && <EventTargetChanges key={doneCount} targetId={targetId} />}

      {editing && (
        <EventTargetForm settings={target.settings} saving={loading} errorMessage={errorMessage}
                         onSave={handleSave} onClose={() => setEditing(false)} />
      )}
      <ConfirmDialog question={question} onClose={() => setQuestion(null)} />
    </>
  );
}
