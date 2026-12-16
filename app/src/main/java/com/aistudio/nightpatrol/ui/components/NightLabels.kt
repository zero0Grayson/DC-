package com.aistudio.nightpatrol.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aistudio.nightpatrol.model.BackgroundSkin
import com.aistudio.nightpatrol.model.CharacterSkin
import com.aistudio.nightpatrol.model.Difficulty
import com.aistudio.nightpatrol.model.ObstacleSkin
import com.aistudio.nightpatrol.model.SkinCategory

/** Localized label of the difficulty level. */
@Composable
fun Difficulty.label(): String = stringResource(displayNameRes)

/** Localized title of the skin category tab. */
@Composable
fun SkinCategory.title(): String = stringResource(titleRes)

/** Localized one-line description of the skin category. */
@Composable
fun SkinCategory.description(): String = stringResource(descRes)

/** Localized name of the character, falling back to the default nickname of the custom slot. */
@Composable
fun CharacterSkin.displayName(): String = if (name.isNotBlank()) name else stringResource(nameRes)

/** Localized name of the obstacle skin. */
@Composable
fun ObstacleSkin.displayName(): String = stringResource(nameRes)

/** Localized name of the background skin. */
@Composable
fun BackgroundSkin.displayName(): String = stringResource(nameRes)
