package com.pdlayer.kumogram.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import com.pdlayer.kumogram.design.KumoCornerRadius

val KumoShapes = Shapes(
    extraSmall = RoundedCornerShape(KumoCornerRadius.ExtraSmall.dp),
    small = RoundedCornerShape(KumoCornerRadius.Small.dp),
    medium = RoundedCornerShape(KumoCornerRadius.Medium.dp),
    large = RoundedCornerShape(KumoCornerRadius.Large.dp),
    extraLarge = RoundedCornerShape(KumoCornerRadius.ExtraLarge.dp)
)

/** Expressive radii that are not part of the stable [Shapes] set in Material3 1.4. */
val KumoLargeIncreasedShape = RoundedCornerShape(KumoCornerRadius.LargeIncreased.dp)
val KumoExtraLargeIncreasedShape = RoundedCornerShape(KumoCornerRadius.ExtraLargeIncreased.dp)
val KumoExtraExtraLargeShape = RoundedCornerShape(KumoCornerRadius.ExtraExtraLarge.dp)
