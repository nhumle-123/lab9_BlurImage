package com.tech.codelab.blurimage.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkInfo
import com.tech.codelab.blurimage.R
import com.tech.codelab.blurimage.data.BlurAmount
import com.tech.codelab.blurimage.ui.theme.BlurImageTheme

@Composable
fun BlurScreen(blurViewModel: BlurViewModel = viewModel(factory = BlurViewModel.Factory)) {
    val uiState by blurViewModel.blurUiState.collectAsStateWithLifecycle()
    val workInfo by blurViewModel.outputWorkInfo.collectAsStateWithLifecycle(initialValue = null)

    BlurImageTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            BlurScreenContent(
                blurUiState = uiState,
                blurAmountOptions = blurViewModel.blurAmount,
                applyBlur = blurViewModel::applyBlur,
                cancelWork = blurViewModel::cancelWork,
                workInfo = workInfo
            )
        }
    }
}

@Composable
fun BlurScreenContent(
    blurUiState: BlurUiState,
    blurAmountOptions: List<BlurAmount>,
    applyBlur: (Int) -> Unit,
    cancelWork: () -> Unit,
    workInfo: WorkInfo?,
) {
    var selectedValue by rememberSaveable { mutableStateOf(1) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .padding(dimensionResource(id = R.dimen.padding_small))
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.android_cupcake),
            contentDescription = stringResource(id = R.string.description_image),
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp),
            contentScale = ContentScale.Fit
        )

        BlurAmountContent(
            selectedValue = selectedValue,
            blurAmounts = blurAmountOptions,
            modifier = Modifier.fillMaxWidth(),
            onSelectedValueChange = { selectedValue = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        BlurActions(
            blurUiState = blurUiState,
            workInfo = workInfo,
            onStartClick = { applyBlur(selectedValue) },
            onSeeFileClick = { uri -> showBlurredImage(context, uri) },
            onCancelClick = cancelWork,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun BlurAmountContent(
    selectedValue: Int,
    blurAmounts: List<BlurAmount>,
    modifier: Modifier = Modifier,
    onSelectedValueChange: (Int) -> Unit
) {
    Column(modifier = modifier.selectableGroup()) {
        Text(
            text = stringResource(id = R.string.blur_title),
            style = MaterialTheme.typography.headlineSmall
        )
        blurAmounts.forEach { amount ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        role = Role.RadioButton,
                        selected = (selectedValue == amount.blurAmount),
                        onClick = { onSelectedValueChange(amount.blurAmount) }
                    )
                    .padding(4.dp)
            ) {
                RadioButton(
                    selected = (selectedValue == amount.blurAmount),
                    onClick = null,
                    modifier = Modifier.size(48.dp),
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary
                    )
                )
                Text(text = stringResource(amount.blurAmountRes))
            }
        }
    }
}

@Composable
fun BlurActions(
    blurUiState: BlurUiState,
    workInfo: WorkInfo?,
    onStartClick: () -> Unit,
    onSeeFileClick: (String) -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (workInfo?.state) {
            WorkInfo.State.RUNNING -> {
                CircularProgressIndicator()
                Text("Đang làm mờ ảnh...")
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onCancelClick) { Text("Hủy") }
            }

            WorkInfo.State.SUCCEEDED -> {
                val outputUri = workInfo.outputData.getString("KEY_IMAGE_URI")
                Text("Làm mờ thành công!")
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { onSeeFileClick(outputUri ?: "") }) {
                    Text("Xem ảnh đã làm mờ")
                }
            }

            WorkInfo.State.FAILED -> {
                Text("Làm mờ thất bại!")
            }

            else -> {
                Button(onClick = onStartClick) {
                    Text(text = stringResource(id = R.string.start))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun BlurScreenContentPreview() {
    BlurImageTheme {
        BlurScreenContent(
            blurUiState = BlurUiState.Default,
            blurAmountOptions = listOf(BlurAmount(R.string.blur_lv_1, 1)),
            applyBlur = {},
            cancelWork = {},
            workInfo = null
        )
    }
}

private fun showBlurredImage(context: Context, currentUri: String) {
    if (currentUri.isNotEmpty()) {
        val uri = Uri.parse(currentUri)
        val actionView = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(actionView)
    }
}
