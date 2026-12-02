// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - InspectorSheet
 *
 * 将桌面版 InspectorForm.qml 包装为 BottomSheet。
 */
package org.musescore.android.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import org.musescore.android.ui.components.inspector.InspectorForm
import org.musescore.android.ui.score.ScoreEditViewModel

/**
 * Inspector 主面板弹层。
 * 根据当前选中元素类型路由到对应子面板。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectorSheet(
    viewModel: ScoreEditViewModel,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        InspectorForm(viewModel)
    }
}
