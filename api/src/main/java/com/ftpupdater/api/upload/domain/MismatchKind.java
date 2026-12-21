package com.ftpupdater.api.upload.domain;

/** [도메인] 저장소와 목록(DB)이 어긋난 모양 */
public enum MismatchKind {

    /** 저장소에는 있는데 목록에 없음 → 이 프로그램을 거치지 않고 생긴 파일 */
    NOT_IN_LIST,

    /** 목록에는 있는데 저장소에 없음 → 이 프로그램을 거치지 않고 사라진 파일 */
    NOT_IN_STORAGE,

    /** 둘 다 있는데 크기가 다름 → 이 프로그램을 거치지 않고 바뀐 파일 */
    SIZE_DIFFERENT,

    /** 저장소의 이름을 이 프로그램의 폴더·파일 이름으로 바꿀 수 없음 (빈 이름, 너무 긺 등). 목록에 넣지 못함 */
    UNSUPPORTED_NAME
}
