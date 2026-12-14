package com.thebugbusters.noriweatherapp.feature.settings

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thebugbusters.noriweatherapp.BuildConfig
import com.thebugbusters.noriweatherapp.R
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriTheme
import com.thebugbusters.noriweatherapp.core.designsystem.theme.NoriWeatherAppTheme
import com.thebugbusters.noriweatherapp.domain.model.AppLanguage
import com.thebugbusters.noriweatherapp.domain.model.TemperatureUnit
import org.koin.compose.viewmodel.koinViewModel

/**
 * Configurações gerais do app, abertas pelo botão da tela Clima: idioma, unidade de
 * temperatura e "Sobre o app". As escolhas valem ao tocar em Salvar.
 *
 * Mesma aparência do diálogo de preferências do Chat IA: cabeçalho com voltar, seções em
 * cartões, opções em pílulas e botão de salvar em largura total.
 */
@Composable
fun SettingsDialog(
    onDismiss: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    // Só abre com os valores salvos, para o formulário não começar com o padrão.
    settings?.let { current ->
        SettingsDialogContent(
            initial = current,
            onDismiss = onDismiss,
            onSave = { chosen ->
                // Fecha antes de salvar: um idioma novo recria a Activity.
                onDismiss()
                if (chosen != current) viewModel.save(chosen)
            },
        )
    }
}

@Composable
private fun SettingsDialogContent(
    initial: GeneralSettings,
    onDismiss: () -> Unit,
    onSave: (GeneralSettings) -> Unit,
) {
    var language by rememberSaveable { mutableStateOf(initial.language) }
    var unit by rememberSaveable { mutableStateOf(initial.unit) }
    var aboutExpanded by rememberSaveable { mutableStateOf(false) }
    var privacyExpanded by rememberSaveable { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                DialogHeader(onClose = onDismiss)

                LanguageSection(selected = language, onSelect = { language = it })

                UnitSection(selected = unit, onSelect = { unit = it })

                ExpandableCard(
                    title = R.string.settings_about,
                    expandDescription = R.string.settings_about_expand,
                    collapseDescription = R.string.settings_about_collapse,
                    expanded = aboutExpanded,
                    onToggle = { aboutExpanded = it },
                ) {
                    AboutContent()
                }

                ExpandableCard(
                    title = R.string.privacy_title,
                    expandDescription = R.string.privacy_expand,
                    collapseDescription = R.string.privacy_collapse,
                    expanded = privacyExpanded,
                    onToggle = { privacyExpanded = it },
                ) {
                    PrivacyContent()
                }

                Button(
                    onClick = { onSave(GeneralSettings(language, unit)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = CircleShape,
                ) {
                    Text(
                        text = stringResource(R.string.settings_save),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogHeader(onClose: () -> Unit) {
    val colors = NoriTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            onClick = onClose,
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = colors.cardContainer,
            border = BorderStroke(1.dp, colors.cardBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.settings_cancel),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguageSection(selected: AppLanguage, onSelect: (AppLanguage) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(R.string.settings_language)
        SettingsCard {
            FlowRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppLanguage.entries.forEach { language ->
                    Pill(
                        // Cada idioma aparece no próprio idioma, para quem não lê o atual achar o seu.
                        label = stringResource(language.nativeNameRes()),
                        selected = language == selected,
                        onClick = { onSelect(language) },
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitSection(selected: TemperatureUnit, onSelect: (TemperatureUnit) -> Unit) {
    val options = listOf(
        TemperatureUnit.CELSIUS to R.string.settings_unit_celsius,
        TemperatureUnit.FAHRENHEIT to R.string.settings_unit_fahrenheit,
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(R.string.settings_unit)
        SettingsCard {
            Row(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { (unit, label) ->
                    Pill(
                        label = stringResource(label),
                        selected = unit == selected,
                        onClick = { onSelect(unit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Cartão retrátil com título: "Sobre o app" e "Política de privacidade". */
@Composable
private fun ExpandableCard(
    @StringRes title: Int,
    @StringRes expandDescription: Int,
    @StringRes collapseDescription: Int,
    expanded: Boolean,
    onToggle: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    val rotation by animateFloatAsState(if (expanded) 270f else 90f, label = "expandableChevron")
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = expanded, role = Role.Button, onValueChange = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(
                    if (expanded) collapseDescription else expandDescription,
                ),
                modifier = Modifier.rotate(rotation),
            )
        }
        AnimatedVisibility(visible = expanded) {
            content()
        }
    }
}

@Composable
private fun AboutContent() {
    val bodyStyle = MaterialTheme.typography.bodyMedium
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val linkStyles = linkStyles()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.settings_about_description), style = bodyStyle, color = muted)

        HorizontalDivider(color = NoriTheme.colors.cardBorder)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AboutSubtitle(R.string.settings_about_team_title)
            Text(
                text = stringResource(R.string.settings_about_team_name),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            TeamMembers.forEach { member ->
                Text(
                    text = buildAnnotatedString {
                        append(member.name)
                        append(" · ")
                        withLink(LinkAnnotation.Url("https://github.com/${member.github}", linkStyles)) {
                            append("@${member.github}")
                        }
                    },
                    style = bodyStyle,
                    color = muted,
                )
            }
        }

        HorizontalDivider(color = NoriTheme.colors.cardBorder)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AboutSubtitle(R.string.settings_about_credits_title)
            CreditLines.forEach { credit ->
                Text(text = htmlText(credit, linkStyles), style = bodyStyle, color = muted)
            }
        }

        HorizontalDivider(color = NoriTheme.colors.cardBorder)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(text = htmlText(R.string.settings_about_hackathon, linkStyles), style = bodyStyle, color = muted)
        }
    }
}

/**
 * Versão curta da política de privacidade, nos três idiomas do app.
 * A versão completa fica em `docs/POLITICA_DE_PRIVACIDADE.md`; as duas mudam juntas.
 */
@Composable
private fun PrivacyContent() {
    val bodyStyle = MaterialTheme.typography.bodyMedium
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val linkStyles = linkStyles()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = stringResource(R.string.privacy_effective),
            style = MaterialTheme.typography.labelMedium,
            color = muted,
        )
        PrivacySections.forEach { (title, body) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AboutSubtitle(title)
                Text(text = htmlText(body, linkStyles), style = bodyStyle, color = muted)
            }
        }
    }
}

@Composable
private fun SectionTitle(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun AboutSubtitle(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val colors = NoriTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardContainer,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            content()
        }
    }
}

/** Pílula de escolha única: azul-claro quando ativa, com borda quando inativa (igual ao chat). */
@Composable
private fun Pill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoriTheme.colors
    Surface(
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = CircleShape,
        color = if (selected) colors.accentContainer else colors.cardContainer,
        contentColor = if (selected) colors.onAccentContainer else MaterialTheme.colorScheme.onSurface,
        border = if (selected) null else BorderStroke(1.dp, colors.cardBorder),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun linkStyles() = TextLinkStyles(
    style = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    ),
)

/** Texto do `strings.xml` com links `<a href>` (dentro de CDATA), clicáveis. */
@Composable
private fun htmlText(@StringRes id: Int, linkStyles: TextLinkStyles): AnnotatedString =
    AnnotatedString.fromHtml(stringResource(id), linkStyles = linkStyles)

private data class TeamMember(val name: String, val github: String)

/** Nomes próprios: iguais em todos os idiomas. */
private val TeamMembers = listOf(
    TeamMember("Maria Eduarda Oliveira", "Madu-SD-Oliveira"),
    TeamMember("Jilvan Candido da Silva", "jilvanx"),
    TeamMember("Renan Borges", "borgesrenan"),
    TeamMember("Jenniffer Martins", "jenniffermartinsf"),
)

private val CreditLines = listOf(
    R.string.settings_credit_weather,
    R.string.settings_credit_stations,
    R.string.settings_credit_icons,
    R.string.settings_credit_animated_icons,
    R.string.settings_credit_font,
)

private val PrivacySections = listOf(
    R.string.privacy_summary_title to R.string.privacy_summary,
    R.string.privacy_location_title to R.string.privacy_location,
    R.string.privacy_services_title to R.string.privacy_services,
    R.string.privacy_gemini_title to R.string.privacy_gemini,
    R.string.privacy_device_title to R.string.privacy_device,
    R.string.privacy_controls_title to R.string.privacy_controls,
    R.string.privacy_contact_title to R.string.privacy_contact,
)

@StringRes
internal fun AppLanguage.nativeNameRes(): Int = when (this) {
    AppLanguage.PORTUGUESE -> R.string.language_portuguese
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.SPANISH -> R.string.language_spanish
}

@Preview(name = "Configurações — claro", showBackground = true, heightDp = 820)
@Preview(
    name = "Configurações — escuro",
    showBackground = true,
    heightDp = 820,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Composable
private fun SettingsDialogPreview() {
    NoriWeatherAppTheme {
        SettingsDialogContent(
            initial = GeneralSettings(AppLanguage.PORTUGUESE, TemperatureUnit.CELSIUS),
            onDismiss = {},
            onSave = {},
        )
    }
}
