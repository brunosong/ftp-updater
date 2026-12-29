package com.ftpupdater.admin.event.domain;

/**
 * [도메인] 못 보낸 이벤트의 수. 아주 많이 쌓일 수 있어서 LIMIT 까지만 셉니다. (LIMIT 이면 "그만큼 이상")
 *
 * @param waiting 보낼 차례를 기다리거나 보내는 중인 것
 * @param stopped 하루 동안 실패해서 멈춘 것
 */
public record EventCounts(int waiting, int stopped) {

    public static final int LIMIT = 1000;
}
