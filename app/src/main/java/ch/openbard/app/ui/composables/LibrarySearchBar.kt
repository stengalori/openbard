package ch.openbard.app.ui.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewDynamicColors
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ch.openbard.app.R
import ch.openbard.app.ui.theme.OpenBardTheme

private val SearchOuterPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)

@Stable
internal class LibrarySearchState internal constructor(
    val textFieldState: TextFieldState,
) {
    val query: String
        get() = textFieldState.text.toString()

    fun clear() {
        textFieldState.clearText()
    }
}

@Composable
internal fun rememberLibrarySearchState(): LibrarySearchState {
    val textFieldState = rememberTextFieldState()

    return remember(textFieldState) {
        LibrarySearchState(textFieldState)
    }
}

@Composable
internal fun LibrarySearchLayout(
    searchState: LibrarySearchState,
    placeholder: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier) {
        LibrarySearchField(
            searchState = searchState,
            placeholder = placeholder,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(SearchOuterPadding),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
        ) {
            content()
        }
    }
}

@Composable
private fun LibrarySearchField(
    searchState: LibrarySearchState,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var wasImeVisible by remember { mutableStateOf(false) }

    LaunchedEffect(imeVisible) {
        if (wasImeVisible && !imeVisible) {
            focusManager.clearFocus()
        }
        wasImeVisible = imeVisible
    }

    val clearLabel = stringResource(R.string.clear_search)
    val clearButton: (@Composable () -> Unit)? =
        if (searchState.textFieldState.text.isNotEmpty()) {
            {
                IconButton(onClick = searchState::clear) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = clearLabel,
                    )
                }
            }
        } else {
            null
        }

    TextField(
        state = searchState.textFieldState,
        modifier = modifier,
        shape = CircleShape,
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
            )
        },
        trailingIcon = clearButton,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { keyboardController?.hide() },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

@Composable
internal fun SearchNoResults(
    supporting: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveEmptyState(
        title = stringResource(R.string.search_no_results_title),
        supporting = supporting,
        iconRes = R.drawable.ic_search,
        shape = EmptyStateShape.Cookie,
        modifier = modifier.fillMaxSize(),
        action = {
            Button(onClick = onClear) {
                Text(stringResource(R.string.clear_search))
            }
        },
    )
}

@Composable
@Preview
@PreviewLightDark
@PreviewDynamicColors
private fun LibrarySearchLayoutPreview() {
    OpenBardTheme {
        LibrarySearchLayout(
            searchState = rememberLibrarySearchState(),
            placeholder = "Search songs, artists and albums",
            modifier = Modifier.fillMaxSize(),
            content = { Text("Library") },
        )
    }
}
