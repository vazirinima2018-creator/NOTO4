package com.nimavaziri.noto.ui
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nimavaziri.noto.data.preferences.UserPreferences
enum class FantasyAvatarOption(
    val id: String,
    val labelFa: String,
    val labelEn: String
) {
    FOREST_MAGE("forest-mage", "جادوگر جنگل", "Forest Mage"),
    STAR_FOX("star-fox", "روباه ستاره‌بان", "Starlight Kitsune"),
    DAWN_KNIGHT("dawn-knight", "شوالیه سپیده‌دم", "Dawn Knight"),
    WOODLAND_ELF("woodland-elf", "الف بیشه‌زار", "Woodland Elf"),
    WISE_OWL("wise-owl", "جغد کیمیاگر", "Alchemist Owl"),
    JADE_DRAGON("jade-dragon", "اژدهای یشمی", "Jade Dragonling"),
    MOON_MYSTIC("moon-mystic", "بانوی مهتاب", "Moon Mystic"),
    ARCANE_CAT("arcane-cat", "گربه افسونگر", "Arcane Cat");
    companion object {
        fun fromId(id: String): FantasyAvatarOption =
            entries.firstOrNull { it.id == id } ?: FOREST_MAGE
    }
}
enum class AuraOption(
    val id: String,
    val labelFa: String,
    val labelEn: String,
    val bgOuter: Color,
    val bgInner: Color,
    val ring: Color
) {
    FOREST("forest", "سبز جنگلی", "Forest Teal", Color(0xFFD4ECE3), Color(0xFF95D5BE), Color(0xFF286B5D)),
    AMBER("amber", "طلایی سپیده", "Sunlit Amber", Color(0xFFFEF0C7), Color(0xFFFCD34D), Color(0xFFB45309)),
    ASTRAL("astral", "لاجوردی شب", "Astral Indigo", Color(0xFFE0E7FF), Color(0xFFA5B4FC), Color(0xFF4338CA)),
    ROSE("rose", "یاقوتی", "Ruby Blossom", Color(0xFFFCE7F3), Color(0xFFF9A8D4), Color(0xFFBE185D)),
    TERRACOTTA("terracotta", "مس و پاییز", "Terracotta", Color(0xFFFBE5D8), Color(0xFFF0B89A), Color(0xFF8F4E32)),
    VIOLET("violet", "بنفش جادویی", "Arcane Violet", Color(0xFFEDE9FE), Color(0xFFC4B5FD), Color(0xFF6D28D9));
    companion object {
        fun fromId(id: String): AuraOption =
            entries.firstOrNull { it.id == id } ?: FOREST
    }
}
@Composable
fun FantasyVectorAvatar(
    avatarId: String,
    auraId: String,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val avatar = FantasyAvatarOption.fromId(avatarId)
    val aura = AuraOption.fromId(auraId)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val r = w * 0.47f
        val center = Offset(w / 2f, w / 2f)
        drawCircle(color = aura.bgOuter, radius = r, center = center)
        drawCircle(color = aura.bgInner, radius = r * 0.72f, center = Offset(w / 2f, w * 0.54f))
        drawCircle(color = aura.ring, radius = r, center = center, style = Stroke(width = w * 0.045f))
        // Cloak / Shoulders
        val cloakColor = when (avatar) {
            FantasyAvatarOption.FOREST_MAGE -> Color(0xFF1F5E50)
            FantasyAvatarOption.STAR_FOX -> Color(0xFFEA580C)
            FantasyAvatarOption.DAWN_KNIGHT -> Color(0xFF475569)
            FantasyAvatarOption.WOODLAND_ELF -> Color(0xFF15803D)
            FantasyAvatarOption.WISE_OWL -> Color(0xFF78350F)
            FantasyAvatarOption.JADE_DRAGON -> Color(0xFF059669)
            FantasyAvatarOption.MOON_MYSTIC -> Color(0xFF4C1D95)
            FantasyAvatarOption.ARCANE_CAT -> Color(0xFF1E1B4B)
        }
        drawArc(
            color = cloakColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.24f, w * 0.66f),
            size = Size(w * 0.52f, w * 0.42f)
        )
        // Face / Head
        val faceColor = when (avatar) {
            FantasyAvatarOption.STAR_FOX -> Color(0xFFF97316)
            FantasyAvatarOption.WISE_OWL -> Color(0xFF92400E)
            FantasyAvatarOption.JADE_DRAGON -> Color(0xFF10B981)
            FantasyAvatarOption.ARCANE_CAT -> Color(0xFF1E1B4B)
            else -> Color(0xFFFDE2C8)
        }
        drawCircle(color = faceColor, radius = w * 0.19f, center = Offset(w * 0.5f, w * 0.52f))
        // Fantasy Hat / Ears / Crown per archetype
        val hatPath = Path()
        when (avatar) {
            FantasyAvatarOption.FOREST_MAGE, FantasyAvatarOption.ARCANE_CAT -> {
                hatPath.moveTo(w * 0.30f, w * 0.40f)
                hatPath.lineTo(w * 0.53f, w * 0.12f)
                hatPath.lineTo(w * 0.70f, w * 0.40f)
                hatPath.close()
                drawPath(hatPath, color = cloakColor)
            }
            FantasyAvatarOption.STAR_FOX, FantasyAvatarOption.WISE_OWL -> {
                hatPath.moveTo(w * 0.32f, w * 0.44f)
                hatPath.lineTo(w * 0.25f, w * 0.20f)
                hatPath.lineTo(w * 0.44f, w * 0.35f)
                hatPath.moveTo(w * 0.68f, w * 0.44f)
                hatPath.lineTo(w * 0.75f, w * 0.20f)
                hatPath.lineTo(w * 0.56f, w * 0.35f)
                drawPath(hatPath, color = faceColor)
            }
            else -> {
                hatPath.moveTo(w * 0.38f, w * 0.34f)
                hatPath.lineTo(w * 0.50f, w * 0.18f)
                hatPath.lineTo(w * 0.62f, w * 0.34f)
                hatPath.close()
                drawPath(hatPath, color = Color(0xFFFBBF24))
            }
        }
        // Eyes
        val eyeColor = if (avatar == FantasyAvatarOption.ARCANE_CAT) Color(0xFFFBBF24) else Color(0xFF1E293B)
        drawCircle(color = eyeColor, radius = w * 0.026f, center = Offset(w * 0.43f, w * 0.52f))
        drawCircle(color = eyeColor, radius = w * 0.026f, center = Offset(w * 0.57f, w * 0.52f))
        // Sparkle star
        drawCircle(color = Color(0xFFFDE047), radius = w * 0.035f, center = Offset(w * 0.78f, w * 0.24f))
    }
}
@Composable
fun UserProfileBannerCard(
    prefs: UserPreferences,
    isPersian: Boolean,
    pageContextLabel: String,
    onEditClick: () -> Unit
) {
    val avatar = FantasyAvatarOption.fromId(prefs.userAvatarId)
    val charTitle = if (isPersian) avatar.labelFa else avatar.labelEn
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FantasyVectorAvatar(
                avatarId = prefs.userAvatarId,
                auraId = prefs.userAuraId,
                size = 56.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$pageContextLabel ${prefs.userFullName}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = listOfNotNull(
                        prefs.userRoleTitle.takeIf { it.isNotBlank() },
                        prefs.userCity.takeIf { it.isNotBlank() },
                        charTitle
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (prefs.userBioMotto.isNotBlank()) {
                    Text(
                        text = prefs.userBioMotto,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(
                onClick = onEditClick,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isPersian) "پروفایل" else "Profile")
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileEditorSheet(
    prefs: UserPreferences,
    isPersian: Boolean,
    onDismiss: () -> Unit,
    onSave: (fullName: String, roleTitle: String, city: String, bioMotto: String, avatarId: String, auraId: String) -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf(prefs.userFullName) }
    var roleTitle by rememberSaveable { mutableStateOf(prefs.userRoleTitle) }
    var city by rememberSaveable { mutableStateOf(prefs.userCity) }
    var bioMotto by rememberSaveable { mutableStateOf(prefs.userBioMotto) }
    var avatarId by rememberSaveable { mutableStateOf(prefs.userAvatarId) }
    var auraId by rememberSaveable { mutableStateOf(prefs.userAuraId) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FantasyVectorAvatar(avatarId = avatarId, auraId = auraId, size = 72.dp)
                    Column {
                        Text(
                            text = if (isPersian) "پروفایل و وکتور فانتزی" else "Profile & Fantasy Vector",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = fullName.ifBlank { if (isPersian) "نام کاربر" else "User Name" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            item {
                Text(
                    text = if (isPersian) "انتخاب کاراکتر وکتور فانتزی" else "Choose Fantasy Vector",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FantasyAvatarOption.entries.forEach { opt ->
                        FilterChip(
                            selected = avatarId == opt.id,
                            onClick = { avatarId = opt.id },
                            label = { Text(if (isPersian) opt.labelFa else opt.labelEn) }
                        )
                    }
                }
            }
            item {
                Text(
                    text = if (isPersian) "رنگ هاله" else "Aura Color",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuraOption.entries.forEach { opt ->
                        FilterChip(
                            selected = auraId == opt.id,
                            onClick = { auraId = opt.id },
                            label = { Text(if (isPersian) opt.labelFa else opt.labelEn) }
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (isPersian) "نام شما (الزامی)" else "Your Name (required)") },
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (isPersian) "شغل یا نقش" else "Role or Craft") },
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (isPersian) "شهر" else "City") },
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = bioMotto,
                    onValueChange = { bioMotto = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (isPersian) "شعار شخصی یا معرفی کوتاه" else "Personal Motto") },
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                Button(
                    onClick = {
                        if (fullName.isNotBlank()) {
                            onSave(fullName.trim(), roleTitle.trim(), city.trim(), bioMotto.trim(), avatarId, auraId)
                        }
                    },
                    enabled = fullName.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (isPersian) "ذخیره پروفایل و وکتور" else "Save Profile & Vector")
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
