// 서버를 부르는 일을 할 때 화면마다 똑같이 필요한 것: 하는 중인지, 오류 글자, 실행하기.
//
//   const { loading, errorMessage, run } = useServerWork();
//   run(async () => { ...서버 부르기... });
//
// run 은 하는 동안 loading 을 true 로 하고, 실패하면 errorMessage 를 채웁니다. 성공하면 true, 실패하면 false 를 돌려줍니다.
import { useState } from 'react';

export function useServerWork() {
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  async function run(work) {
    setLoading(true);
    setErrorMessage('');
    try {
      await work();
      return true;
    } catch (error) {
      setErrorMessage(error.message);
      return false;
    } finally {
      setLoading(false);
    }
  }

  return { loading, errorMessage, run };
}
