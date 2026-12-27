package io.appfactory.stitchtally.ui.screens.subscription

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.stitchtally.R
import io.appfactory.stitchtally.platform.AppTier
import io.appfactory.stitchtally.platform.BillingCatalogState
import io.appfactory.stitchtally.platform.BillingPlanOption
import io.appfactory.stitchtally.platform.BillingProductOffer
import io.appfactory.stitchtally.platform.DistributionInfo
import io.appfactory.stitchtally.ui.components.ProBadgePill
import io.appfactory.stitchtally.ui.theme.TabularMetricStyle

private const val PLAY_SUBS_BASE_URL = "https://play.google.com/store/account/subscriptions"
private val FreeBenefits =
    listOf(
        R.string.sub_free_b1,
        R.string.sub_free_b2,
        R.string.sub_free_b3,
        R.string.sub_free_b4,
    )
private val ProBenefits =
    listOf(
        R.string.sub_pro_b1,
        R.string.sub_pro_b2,
        R.string.sub_pro_b3,
        R.string.sub_pro_b4,
        R.string.sub_pro_b5,
    )

@Suppress("LongMethod")
@Composable
fun SubscriptionScreen(
    tier: AppTier,
    isBillingLive: Boolean,
    selectedPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    billingCatalog: BillingCatalogState = BillingCatalogState(),
    isFossBuild: Boolean = DistributionInfo.IS_FOSS,
    onSelectPlan: (BillingPlanOption) -> Unit = {},
    onPurchasePlan: (BillingPlanOption, Activity?) -> Unit = { _, _ -> },
    onTogglePro: (Boolean) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var activePlan by remember(selectedPlan) { mutableStateOf(selectedPlan) }
    val selectedOffer = billingCatalog.offers[activePlan]

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SubscriptionTopBar(onBack = onBack)
            SubscriptionStatusCard(tier = tier, isBillingLive = isBillingLive, isFossBuild = isFossBuild)

            if (!isFossBuild) {
                Text(
                    text = stringResource(R.string.sub_choose_plan),
                    style = MaterialTheme.typography.titleMedium,
                )
                BillingPlanOption.entries.forEach { plan ->
                    val offer = billingCatalog.offers[plan]
                    AtelierPlanCard(
                        plan = plan,
                        offer = offer,
                        selected = activePlan == plan,
                        onSelect = {
                            activePlan = plan
                            onSelectPlan(plan)
                        },
                    )
                }
            }

            PlanBenefitCard(
                title = stringResource(R.string.sub_free_forever_title),
                benefits = FreeBenefits,
                isProCard = false,
            )
            PlanBenefitCard(
                title = stringResource(R.string.sub_pro_unlocked_title),
                benefits = ProBenefits,
                isProCard = true,
            )

            SubscriptionActionSection(
                tier = tier,
                isBillingLive = isBillingLive,
                isFossBuild = isFossBuild,
                activePlan = activePlan,
                selectedOffer = selectedOffer,
                hasPendingPurchase = billingCatalog.hasPendingPurchase,
                onPrimaryClick = {
                    if (isBillingLive && !isFossBuild) {
                        onPurchasePlan(activePlan, activity)
                    } else {
                        onTogglePro(true)
                    }
                },
                onSwitchToFree = { onTogglePro(false) },
                onRestorePurchases = onRestorePurchases,
                onManagePlaySub = { openPlaySubscriptionManagement(context) },
            )
            SubscriptionLegalFooter(onOpenPrivacy = onOpenPrivacy, onOpenTerms = onOpenTerms)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("btn_subscription_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.auth_back_cd))
        }
        Text(
            text = stringResource(R.string.sub_top_title),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionStatusCard(
    tier: AppTier,
    isBillingLive: Boolean,
    isFossBuild: Boolean,
) {
    val isPro = tier == AppTier.PRO
    Card(
        modifier = Modifier.fillMaxWidth().testTag("card_current_plan"),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (isPro) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
            ),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(if (isPro) R.string.sub_pro_name else R.string.sub_free_name),
                    style = MaterialTheme.typography.titleLarge,
                )
                ProBadgePill(
                    label = stringResource(if (isPro) R.string.sub_badge_active else R.string.sub_badge_free_tier),
                )
            }
            val subtitleRes =
                when {
                    isPro && isBillingLive -> R.string.sub_subtitle_pro_live
                    isPro -> R.string.sub_subtitle_pro_preview
                    isFossBuild -> R.string.sub_subtitle_free_foss
                    else -> R.string.sub_subtitle_free_play
                }
            Text(
                text = stringResource(subtitleRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AtelierPlanCard(
    plan: BillingPlanOption,
    offer: BillingProductOffer?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val priceText = offer?.formattedPrice ?: stringResource(plan.priceRes)
    val cadenceText = formatPlanCadence(plan = plan, offer = offer, priceText = priceText)
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                .testTag(plan.tag),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
            ),
        border =
            if (selected) {
                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(plan.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color =
                            if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                    )
                    plan.badgeRes?.let { badgeRes ->
                        ProBadgePill(label = stringResource(badgeRes))
                    }
                }
                Text(
                    text = priceText,
                    style = TabularMetricStyle.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = cadenceText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun formatPlanCadence(
    plan: BillingPlanOption,
    offer: BillingProductOffer?,
    priceText: String,
): String {
    val introPrice = offer?.introFormattedPrice
    val introIso = offer?.introPeriodIso
    if (plan.isSubscription && !introPrice.isNullOrBlank()) {
        val cycleShort =
            stringResource(
                if (plan == BillingPlanOption.MONTHLY) R.string.cycle_short_monthly else R.string.cycle_short_yearly,
            )
        val periodLabel = introIso?.let { formatIsoPeriod(it) } ?: "7d"
        return stringResource(R.string.plan_intro_then_cycle, introPrice, periodLabel, priceText, cycleShort)
    }
    return stringResource(plan.cadenceRes)
}

@Composable
private fun PlanBenefitCard(
    title: String,
    benefits: List<Int>,
    isProCard: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProBadgePill(label = stringResource(if (isProCard) R.string.sub_badge_pro else R.string.sub_badge_free))
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            benefits.forEach { resId ->
                BenefitBullet(textRes = resId)
            }
        }
    }
}

@Composable
private fun BenefitBullet(
    @StringRes textRes: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            modifier = Modifier.padding(top = 2.dp).size(18.dp),
            tint = MaterialTheme.colorScheme.secondary,
        )
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SubscriptionActionSection(
    tier: AppTier,
    isBillingLive: Boolean,
    isFossBuild: Boolean,
    activePlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
    hasPendingPurchase: Boolean,
    onPrimaryClick: () -> Unit,
    onSwitchToFree: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManagePlaySub: () -> Unit,
) {
    if (tier == AppTier.FREE) {
        val ctaLabel = resolveUpgradeCtaLabel(isBillingLive, isFossBuild, activePlan, selectedOffer)
        Button(
            onClick = onPrimaryClick,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("btn_subscription_upgrade"),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = ctaLabel, textAlign = TextAlign.Center)
        }
        PlanRenewalNotice(
            isFossBuild = isFossBuild,
            isBillingLive = isBillingLive,
            activePlan = activePlan,
            selectedOffer = selectedOffer,
            hasPendingPurchase = hasPendingPurchase,
        )
    } else if (!isBillingLive || isFossBuild) {
        OutlinedButton(
            onClick = onSwitchToFree,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_subscription_downgrade"),
        ) {
            Text(text = stringResource(R.string.sub_switch_free), textAlign = TextAlign.Center)
        }
    }

    if (!isFossBuild) {
        SubscriptionPlayActionRow(
            showManageSub = tier == AppTier.PRO,
            onRestorePurchases = onRestorePurchases,
            onManagePlaySub = onManagePlaySub,
        )
    }
}

@Composable
private fun resolveUpgradeCtaLabel(
    isBillingLive: Boolean,
    isFossBuild: Boolean,
    activePlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
): String {
    val planTitle = stringResource(activePlan.titleRes)
    val priceText = selectedOffer?.formattedPrice ?: stringResource(activePlan.priceRes)
    return when {
        isBillingLive && !isFossBuild && selectedOffer?.hasIntroOffer == true -> {
            val cycleShort =
                stringResource(
                    if (activePlan == BillingPlanOption.MONTHLY) {
                        R.string.cycle_short_monthly
                    } else {
                        R.string.cycle_short_yearly
                    },
                )
            stringResource(
                R.string.cta_start_intro_7d,
                selectedOffer.introFormattedPrice.orEmpty(),
                priceText,
                cycleShort,
            )
        }
        isBillingLive && !isFossBuild -> stringResource(R.string.sub_cta_upgrade_live, planTitle, priceText)
        isFossBuild -> stringResource(R.string.sub_cta_unlock_foss)
        else -> stringResource(R.string.sub_cta_unlock_preview, planTitle)
    }
}

@Composable
private fun SubscriptionPlayActionRow(
    showManageSub: Boolean,
    onRestorePurchases: () -> Unit,
    onManagePlaySub: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = onRestorePurchases,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_restore_purchases"),
        ) {
            Icon(Icons.Rounded.Restore, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.action_restore), textAlign = TextAlign.Center)
        }
        if (showManageSub) {
            OutlinedButton(
                onClick = onManagePlaySub,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_manage_subscription"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.sub_manage_sub), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun PlanRenewalNotice(
    isFossBuild: Boolean,
    isBillingLive: Boolean,
    activePlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
    hasPendingPurchase: Boolean,
) {
    val text =
        when {
            hasPendingPurchase -> stringResource(R.string.sub_pending_notice)
            isFossBuild || !isBillingLive -> stringResource(R.string.sub_preview_note)
            !activePlan.isSubscription -> null
            selectedOffer?.hasIntroOffer == true -> {
                val period = selectedOffer.introPeriodIso?.let { formatIsoPeriod(it) } ?: "7 days"
                val price = selectedOffer.formattedPrice
                stringResource(
                    R.string.sub_disclosure_renewal,
                    selectedOffer.introFormattedPrice.orEmpty(),
                    period,
                    price,
                    stringResource(
                        if (activePlan == BillingPlanOption.MONTHLY) {
                            R.string.cycle_short_monthly
                        } else {
                            R.string.cycle_short_yearly
                        },
                    ),
                )
            }
            else -> {
                val price = selectedOffer?.formattedPrice ?: stringResource(activePlan.priceRes)
                stringResource(
                    R.string.sub_disclosure_renewal_standard,
                    price,
                    stringResource(
                        if (activePlan == BillingPlanOption.MONTHLY) {
                            R.string.cycle_short_monthly
                        } else {
                            R.string.cycle_short_yearly
                        },
                    ),
                )
            }
        }
    if (text != null) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionLegalFooter(
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("btn_sub_privacy")) {
            Text(stringResource(R.string.sub_privacy_policy))
        }
        TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("btn_sub_terms")) {
            Text(stringResource(R.string.sub_terms_of_service))
        }
    }
}

private fun formatIsoPeriod(iso: String): String =
    when (iso.uppercase()) {
        "P7D", "P1W" -> "7 days"
        "P1M" -> "1 month"
        "P1Y" -> "1 year"
        else -> iso
    }

private fun openPlaySubscriptionManagement(context: Context) {
    val deepLink =
        "$PLAY_SUBS_BASE_URL?sku=${BillingPlanOption.MONTHLY.id}&package=${context.packageName}"
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_SUBS_BASE_URL)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }
}
