package com.thebugbusters.noriweatherapp.core.designsystem.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.thebugbusters.noriweatherapp.core.common.UiText

/** Resolve o [UiText] com os recursos do idioma atual. */
@Composable
@ReadOnlyComposable
fun UiText.asString(): String = stringResource(id, *args.toTypedArray())
