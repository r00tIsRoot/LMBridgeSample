package com.isroot.lmbridgesample.core.ui.theme

import androidx.compose.ui.unit.dp

/** 여백 단계. 화면·컴포넌트는 수치 대신 이 단계를 쓴다. */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** 모서리 반경 단계. */
object Radius {
    val sm = 6.dp
    val md = 12.dp
    val lg = 20.dp
    /** 입력창처럼 양 끝이 둥근 알약형. */
    val pill = 28.dp
}

/** 대화 화면 고유 치수. */
object ChatDimens {
    /** 사용자 말풍선이 화면 왼쪽에 남기는 최소 여백(긴 메시지도 오른쪽 정렬로 보이게). */
    val userBubbleStartInset = 48.dp
    val avatarSmall = 24.dp
    val avatarLarge = 56.dp
}
