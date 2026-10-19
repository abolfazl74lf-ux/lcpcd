package com.example.colorimeter

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.colorimeterDataStore: DataStore<Preferences> by preferencesDataStore(name = "colorimeter_preferences")

enum class ReticleShape(val displayName: String) {
    POINT("Point (1px)"),
    CIRCLE("Circle Area"),
    BOX("Box Area"),
    FREEHAND("Custom Freehand")
}

enum class ColorimeterInputMode(val displayName: String, val tabIndex: Int) {
    LIVE_CAMERA("Live Camera", 0),
    FROM_IMAGE("From Image", 1)
}

enum class CameraFacing(val displayName: String) {
    BACK("Rear Sensor (Back)"),
    FRONT("Front Sensor (Selfie)")
}

enum class ColorimeterFocusMode(val displayName: String, val description: String) {
    AUTO("Auto (Continuous)", "Continuous auto-focus for general colorimetry"),
    MACRO("Macro (Close-up)", "Locked close-range focus for petri dishes & tubes"),
    INFINITY("Infinity (Far)", "Fixed infinity focus for distant targets")
}

/**
 * Unified preferences model covering all UI settings and CameraX hardware settings.
 */
data class ColorimeterPreferences(
    // UI Settings
    val reticleShape: ReticleShape = ReticleShape.CIRCLE,
    val reticleSize: Float = 0.12f,
    val inputMode: ColorimeterInputMode = ColorimeterInputMode.LIVE_CAMERA,

    // Camera Hardware Settings
    val cameraFacing: CameraFacing = CameraFacing.BACK,
    val torchEnabled: Boolean = false,
    val exposureCompensationIndex: Int = 0,
    val exposureCompensationEv: Float = 0.0f,
    val focusMode: ColorimeterFocusMode = ColorimeterFocusMode.AUTO
)

sealed class CameraSettingKey<T> {
    data object Facing : CameraSettingKey<CameraFacing>()
    data object Torch : CameraSettingKey<Boolean>()
    data object ExposureIndex : CameraSettingKey<Int>()
    data object ExposureEv : CameraSettingKey<Float>()
    data object Focus : CameraSettingKey<ColorimeterFocusMode>()
    data object ReticleShapeSetting : CameraSettingKey<ReticleShape>()
    data object ReticleSizeSetting : CameraSettingKey<Float>()
    data object InputModeSetting : CameraSettingKey<ColorimeterInputMode>()
}

class ColorimeterPreferencesRepository(private val context: Context) {

    object PreferencesKeys {
        val RETICLE_SHAPE = stringPreferencesKey("reticle_shape")
        val RETICLE_SIZE = floatPreferencesKey("reticle_size")
        val INPUT_MODE = stringPreferencesKey("input_mode")
        val CAMERA_FACING = stringPreferencesKey("camera_facing")
        val TORCH_ENABLED = booleanPreferencesKey("torch_enabled")
        val EXPOSURE_COMPENSATION_INDEX = intPreferencesKey("exposure_compensation_index")
        val EXPOSURE_COMPENSATION_EV = floatPreferencesKey("exposure_compensation_ev")
        val FOCUS_MODE = stringPreferencesKey("focus_mode")
    }

    val preferencesFlow: Flow<ColorimeterPreferences> = context.colorimeterDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val reticleShape = try {
                ReticleShape.valueOf(prefs[PreferencesKeys.RETICLE_SHAPE] ?: ReticleShape.CIRCLE.name)
            } catch (_: Exception) {
                ReticleShape.CIRCLE
            }

            val reticleSize = prefs[PreferencesKeys.RETICLE_SIZE] ?: 0.12f

            val inputMode = try {
                ColorimeterInputMode.valueOf(prefs[PreferencesKeys.INPUT_MODE] ?: ColorimeterInputMode.LIVE_CAMERA.name)
            } catch (_: Exception) {
                ColorimeterInputMode.LIVE_CAMERA
            }

            val cameraFacing = try {
                CameraFacing.valueOf(prefs[PreferencesKeys.CAMERA_FACING] ?: CameraFacing.BACK.name)
            } catch (_: Exception) {
                CameraFacing.BACK
            }

            val torchEnabled = prefs[PreferencesKeys.TORCH_ENABLED] ?: false
            val exposureCompensationIndex = prefs[PreferencesKeys.EXPOSURE_COMPENSATION_INDEX] ?: 0
            val exposureCompensationEv = prefs[PreferencesKeys.EXPOSURE_COMPENSATION_EV] ?: 0.0f

            val focusMode = try {
                ColorimeterFocusMode.valueOf(prefs[PreferencesKeys.FOCUS_MODE] ?: ColorimeterFocusMode.AUTO.name)
            } catch (_: Exception) {
                ColorimeterFocusMode.AUTO
            }

            ColorimeterPreferences(
                reticleShape = reticleShape,
                reticleSize = reticleSize,
                inputMode = inputMode,
                cameraFacing = cameraFacing,
                torchEnabled = torchEnabled,
                exposureCompensationIndex = exposureCompensationIndex,
                exposureCompensationEv = exposureCompensationEv,
                focusMode = focusMode
            )
        }

    suspend fun getInitialPreferences(): ColorimeterPreferences {
        return try {
            preferencesFlow.first()
        } catch (_: Exception) {
            ColorimeterPreferences()
        }
    }

    suspend fun savePreferences(preferences: ColorimeterPreferences) {
        context.colorimeterDataStore.edit { prefs ->
            prefs[PreferencesKeys.RETICLE_SHAPE] = preferences.reticleShape.name
            prefs[PreferencesKeys.RETICLE_SIZE] = preferences.reticleSize
            prefs[PreferencesKeys.INPUT_MODE] = preferences.inputMode.name
            prefs[PreferencesKeys.CAMERA_FACING] = preferences.cameraFacing.name
            prefs[PreferencesKeys.TORCH_ENABLED] = preferences.torchEnabled
            prefs[PreferencesKeys.EXPOSURE_COMPENSATION_INDEX] = preferences.exposureCompensationIndex
            prefs[PreferencesKeys.EXPOSURE_COMPENSATION_EV] = preferences.exposureCompensationEv
            prefs[PreferencesKeys.FOCUS_MODE] = preferences.focusMode.name
        }
    }
}
