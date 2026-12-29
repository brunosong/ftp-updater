// 보낼 곳의 [기다리는 이벤트], [멈춘 이벤트] 탭. 체크해서 다시 보내거나 버립니다.
//   kind      : 'WAITING' 보낼 차례를 기다리거나 보내는 중 / 'STOPPED' 하루 동안 실패해서 멈춤
//   onChanged : 다시 보내거나 버린 뒤에 부릅니다. (위의 요약 숫자를 새로 불러오게)
import { useEffect, useState } from 'react';
import { discardAllEvents, discardEvents, getUnsentEvents, resendAllStoppedEvents, resendEvents } from '../api.js';
import { actionLabel, eventFileText, eventStatusLabel, formatCount, formatDateTime } from '../format.js';
import { useServerWork } from '../useServerWork.js';
import ConfirmDialog from './ConfirmDialog.jsx';
import Panel, { countOf } from './Panel.jsx';
import SelectTable from './SelectTable.jsx';

const PAGE_SIZE = 100;

const TEXTS = {
  WAITING: {
    title: '기다리는 이벤트',
    description: '실패하면 1분, 5분, 30분, 2시간, 6시간마다 저절로 다시 보냅니다. 같은 파일의 앞선 이벤트가 있으면 그것이 나갈 때까지 기다립니다.',
    empty: '기다리는 이벤트가 없습니다. 모두 보냈습니다.',
  },
  STOPPED: {
    title: '멈춘 이벤트',
    description: '하루 동안 실패해서 더 보내지 않는 것입니다. 원인을 고친 뒤 [다시 보내기]를 누르세요.',
    empty: '멈춘 이벤트가 없습니다.',
  },
};

const COLUMNS = [
  { label: '일어난 시각', show: (event) => formatDateTime(event.recordedAt) },
  { label: '작업', show: (event) => <span className={'action action-' + event.action}>{actionLabel(event.action)}</span> },
  { label: '파일', show: (event) => eventFileText(event) },
  { label: '한 사람', show: (event) => event.displayName + ' (' + event.username + ')' },
  { label: '상태', show: (event) => statusText(event) },
  { label: '마지막 실패 이유', show: (event) => event.lastError || '-' },
];

function statusText(event) {
  if (event.attemptCount === 0) {
    return '아직 안 보냄';
  }
  let text = eventStatusLabel(event.status) + ' (' + event.attemptCount + '번 보내 봄)';
  if (event.status === 'WAITING') {
    text += ', 다음 ' + formatDateTime(event.nextAttemptAt);
  }
  return text;
}

export default function UnsentEvents({ targetId, kind, onChanged }) {
  const [events, setEvents] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [selectedIds, setSelectedIds] = useState([]);
  const [doneText, setDoneText] = useState('');   // 방금 한 일의 결과. 없으면 ''
  const [question, setQuestion] = useState(null); // 한 번 더 묻는 창 (ConfirmDialog.jsx)
  const { loading, errorMessage, run } = useServerWork();

  // 탭이 열릴 때 한 번 실행
  useEffect(() => {
    run(() => load([]));
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 줄 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function load(loaded) {
    const last = loaded.length === 0 ? null : loaded[loaded.length - 1];
    const found = await getUnsentEvents(targetId, kind, last, PAGE_SIZE);
    setEvents(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
    if (last === null) {
      setSelectedIds([]);
    }
  }

  /**
   * 다시 보내거나 버리고, 표를 새로 불러옵니다.
   * work 는 한 번에 10,000건까지만 하고 { count, hasMore } 를 돌려줍니다. 더 있으면 끝날 때까지 이어서 부릅니다.
   */
  function handle(work, doneLabel) {
    setDoneText('');
    run(async () => {
      let total = 0;
      let more = true;
      try {
        while (more) {
          const result = await work();
          total += result.count;
          more = result.hasMore;
          setDoneText(formatCount(total) + '건' + doneLabel);
        }
      } finally {
        await load([]);
        onChanged();
      }
    });
  }

  function handleResend() {
    handle(() => resendEvents(targetId, selectedIds), '을 다시 보내게 했습니다. 몇 초 안에 나갑니다.');
  }

  function askResendAll() {
    setQuestion({
      title: '멈춘 이벤트 모두 다시 보내기',
      message: '멈춘 것을 모두 다시 보낼까요? 멈춘 사이에 같은 파일의 다음 이벤트가 이미 나갔다면, 받는 쪽에는 순서가 바뀌어 도착합니다.',
      confirmLabel: '모두 다시 보내기',
      safe: true,
      onConfirm: () => handle(() => resendAllStoppedEvents(targetId), '을 다시 보내게 했습니다. 곧 나갑니다.'),
    });
  }

  function askDiscard() {
    setQuestion({
      title: '이벤트 버리기',
      message: '고른 이벤트 ' + selectedIds.length + '건을 버릴까요? 받는 쪽에 알리지 않게 되고, 되돌릴 수 없습니다. 파일과 파일 기록은 그대로입니다.',
      confirmLabel: '버리기',
      onConfirm: () => handle(() => discardEvents(targetId, selectedIds), '을 버렸습니다.'),
    });
  }

  function askDiscardAll() {
    setQuestion({
      title: TEXTS[kind].title + ' 모두 버리기',
      message: '화면에 보이지 않는 것까지 모두 버릴까요? 받는 쪽에 알리지 않게 되고, 되돌릴 수 없습니다. 파일과 파일 기록은 그대로입니다.',
      confirmLabel: '모두 버리기',
      onConfirm: () => handle(() => discardAllEvents(targetId, kind), '을 버렸습니다.'),
    });
  }

  const noneSelected = loading || selectedIds.length === 0;

  return (
    <Panel title={TEXTS[kind].title} countText={countOf(events, hasMore)} description={TEXTS[kind].description}
           actions={<>
             <button className="secondary-button" disabled={loading} onClick={() => run(() => load([]))}>새로고침</button>
             <button className="secondary-button" disabled={noneSelected} onClick={askDiscard}>버리기</button>
             <button className="secondary-button" disabled={loading || events.length === 0} onClick={askDiscardAll}>모두 버리기</button>
             {kind === 'STOPPED' &&
               <button className="secondary-button" disabled={loading || events.length === 0} onClick={askResendAll}>모두 다시 보내기</button>}
             <button disabled={noneSelected} onClick={handleResend}>{kind === 'STOPPED' ? '다시 보내기' : '지금 보내기'}</button>
           </>}>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      {doneText && <p className="notice">{doneText}</p>}
      <SelectTable items={events} keyName="id" columns={COLUMNS} selectedKeys={selectedIds} onSelect={setSelectedIds}
                   emptyText={loading ? '불러오는 중...' : TEXTS[kind].empty} />
      {hasMore && <button className="secondary-button more-button" disabled={loading} onClick={() => run(() => load(events))}>더 보기</button>}
      <ConfirmDialog question={question} onClose={() => setQuestion(null)} />
    </Panel>
  );
}
