package com.nanami.koishi.feature.tools.fake_detail.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickChip
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.foundation.klickShadowSafeHorizontalScroll
import com.nanami.klickui.components.foundation.klickShadowSafeVerticalScroll
import com.nanami.klickui.components.navigation.KlickScaffold
import com.nanami.klickui.components.navigation.KlickSearchBar
import com.nanami.klickui.components.navigation.KlickTopBar
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.designsystem.adaptive.AdaptiveContentWidth
import com.nanami.koishi.core.designsystem.adaptive.LocalWindowLayoutMode
import com.nanami.koishi.core.designsystem.adaptive.WindowLayoutMode
import com.nanami.koishi.feature.tools.fake_detail.FakeDetailUiEvent
import com.nanami.koishi.feature.tools.fake_detail.FakeDetailUiState
import com.nanami.koishi.feature.tools.fake_detail.canvas.BrandLogoGlyph
import com.nanami.koishi.feature.tools.fake_detail.core.model.FakeDetailCategory
import com.nanami.koishi.feature.tools.fake_detail.core.model.ViewportMode
import com.nanami.koishi.feature.tools.fake_detail.registry.FakeDetailRegistry
import com.nanami.koishi.feature.tools.fake_detail.registry.GeneratorSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FakeDetailHubScreen(
    state: FakeDetailUiState,
    isChinese: Boolean,
    onBack: () -> Unit,
    onEvent: (FakeDetailUiEvent) -> Unit,
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val shadowOffset = KlickTheme.elevation.shadowOffset
    val layoutMode = LocalWindowLayoutMode.current
    val columns = when (layoutMode) {
        WindowLayoutMode.EXPANDED -> 3
        WindowLayoutMode.MEDIUM -> 2
        WindowLayoutMode.COMPACT -> 1
    }

    val visibleBrands = remember(state.hubCategory) {
        FakeDetailRegistry.brands.filter {
            state.hubCategory == FakeDetailCategory.ALL || it.category == state.hubCategory
        }
    }

    val filteredGenerators = remember(state.hubCategory, state.hubSelectedBrand, state.hubSearchQuery, isChinese) {
        val q = state.hubSearchQuery.trim().lowercase(Locale.ROOT)
        FakeDetailRegistry.generators.filter { spec ->
            val catOk = state.hubCategory == FakeDetailCategory.ALL || spec.category == state.hubCategory
            val brandOk = state.hubSelectedBrand == null || spec.brandId == state.hubSelectedBrand
            val brand = FakeDetailRegistry.brandOf(spec.brandId)
            val queryOk = q.isEmpty() ||
                spec.titleZh.lowercase(Locale.ROOT).contains(q) ||
                spec.titleEn.lowercase(Locale.ROOT).contains(q) ||
                spec.descZh.lowercase(Locale.ROOT).contains(q) ||
                spec.descEn.lowercase(Locale.ROOT).contains(q) ||
                brand.nameZh.lowercase(Locale.ROOT).contains(q) ||
                brand.nameEn.lowercase(Locale.ROOT).contains(q)
            catOk && brandOk && queryOk
        }
    }

    val recentDrafts = remember(state.savedProjects) {
        state.savedProjects.sortedByDescending { it.updatedAt }.take(6)
    }
    val dateFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    KlickScaffold(
        topBar = {
            KlickTopBar(
                title = stringResource(R.string.tool_fake_detail_name),
                onNavigateBack = onBack,
            )
        },
    ) { innerPadding ->
        AdaptiveContentWidth(
            maxWidth = 1040.dp,
            modifier = Modifier.padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .klickShadowSafeVerticalScroll(rememberScrollState(), shadowOffset)
                    .padding(horizontal = spacing.gutterLg, vertical = spacing.gutterMd),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                KlickSearchBar(
                    query = state.hubSearchQuery,
                    onQueryChange = { onEvent(FakeDetailUiEvent.OnHubSearchChange(it)) },
                    placeholder = stringResource(R.string.fd_search_hint),
                    onClear = { onEvent(FakeDetailUiEvent.OnHubSearchChange("")) },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .klickShadowSafeHorizontalScroll(rememberScrollState(), shadowOffset),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FakeDetailCategory.entries.forEach { cat ->
                        val label = when (cat) {
                            FakeDetailCategory.ALL -> stringResource(R.string.fd_cat_all)
                            FakeDetailCategory.MESSAGING -> stringResource(R.string.fd_cat_messaging)
                            FakeDetailCategory.AI_TOOLS -> stringResource(R.string.fd_cat_ai)
                        }
                        KlickChip(
                            label = label,
                            selected = state.hubCategory == cat,
                            onClick = { onEvent(FakeDetailUiEvent.OnSelectHubCategory(cat)) },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .klickShadowSafeHorizontalScroll(rememberScrollState(), shadowOffset),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    visibleBrands.forEach { brand ->
                        val selected = state.hubSelectedBrand == brand.id
                        KlickSurface(
                            shape = KlickTheme.shapes.medium,
                            backgroundColor = if (selected) colors.primary else colors.surface,
                            borderColor = if (selected) colors.outlineStrong else colors.outline,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { onEvent(FakeDetailUiEvent.OnSelectHubBrand(brand.id)) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) colors.surface else brand.tintColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BrandLogoGlyph(brandId = brand.id, tint = brand.accentColor, size = 16.dp)
                                }
                                KlickText(
                                    text = brand.displayName(isChinese),
                                    style = KlickTextStyle.LabelLarge,
                                    color = if (selected) colors.contentColorFor(colors.primary) else colors.onSurface,
                                )
                            }
                        }
                    }
                }

                KlickText(
                    text = stringResource(R.string.fd_generators_section, filteredGenerators.size),
                    style = KlickTextStyle.TitleMedium,
                    color = colors.onSurface,
                )

                if (filteredGenerators.isEmpty()) {
                    KlickSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = KlickTheme.shapes.medium,
                        contentPadding = PaddingValues(20.dp),
                    ) {
                        KlickText(
                            text = stringResource(R.string.fd_no_matching_tools),
                            style = KlickTextStyle.BodyMedium,
                            color = colors.onSurfaceMuted,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filteredGenerators.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowItems.forEach { spec ->
                                    GeneratorCard(
                                        spec = spec,
                                        isChinese = isChinese,
                                        onClick = { onEvent(FakeDetailUiEvent.OnOpenGenerator(spec.id, isChinese)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (recentDrafts.isNotEmpty()) {
                    KlickText(
                        text = stringResource(R.string.fd_recent_drafts),
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentDrafts.forEach { proj ->
                            val spec = FakeDetailRegistry.specOf(proj.generatorId)
                            val brand = FakeDetailRegistry.brandOf(spec.brandId)
                            KlickSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = KlickTheme.shapes.medium,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                onClick = { onEvent(FakeDetailUiEvent.OnOpenSavedProject(proj.id)) },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(brand.tintColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BrandLogoGlyph(brandId = brand.id, tint = brand.accentColor, size = 18.dp)
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        KlickText(
                                            text = proj.name,
                                            style = KlickTextStyle.LabelLarge,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val timeStr = if (proj.updatedAt > 0L) dateFmt.format(Date(proj.updatedAt)) else ""
                                        KlickText(
                                            text = "${spec.title(isChinese)} · $timeStr",
                                            style = KlickTextStyle.LabelSmall,
                                            color = colors.onSurfaceMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeneratorCard(
    spec: GeneratorSpec,
    isChinese: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = KlickTheme.colors
    val brand = FakeDetailRegistry.brandOf(spec.brandId)

    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.large,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.tintColor)
                        .border(1.dp, brand.accentColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    BrandLogoGlyph(brandId = brand.id, tint = brand.accentColor, size = 22.dp)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    KlickText(
                        text = spec.title(isChinese),
                        style = KlickTextStyle.TitleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    KlickText(
                        text = brand.displayName(isChinese),
                        style = KlickTextStyle.LabelSmall,
                        color = colors.onSurfaceMuted,
                    )
                }
            }
            KlickText(
                text = spec.description(isChinese),
                style = KlickTextStyle.LabelSmall,
                color = colors.onSurfaceMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                spec.supportedViewports.forEach { vp ->
                    val vpText = when (vp) {
                        ViewportMode.IOS -> "iOS"
                        ViewportMode.ANDROID -> "Android"
                        ViewportMode.DESKTOP -> stringResource(R.string.fd_viewport_desktop)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surfaceSubtle)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        KlickText(text = vpText, style = KlickTextStyle.LabelSmall, color = colors.onSurfaceMuted)
                    }
                }
            }
        }
    }
}
