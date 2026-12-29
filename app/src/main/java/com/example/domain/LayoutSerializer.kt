package com.example.domain

import org.json.JSONArray
import org.json.JSONObject

object LayoutSerializer {

    fun toJson(layout: LabelLayoutConfig): String {
        val obj = JSONObject()
        obj.put("stylePreset", layout.stylePreset.name)
        obj.put("widthMm", layout.widthMm.toDouble())
        obj.put("heightMm", layout.heightMm.toDouble())
        obj.put("marginLeftMm", layout.marginLeftMm.toDouble())
        obj.put("marginRightMm", layout.marginRightMm.toDouble())
        obj.put("marginTopMm", layout.marginTopMm.toDouble())
        obj.put("marginBottomMm", layout.marginBottomMm.toDouble())
        obj.put("showBorder", layout.showBorder)
        obj.put("borderWidthMm", layout.borderWidthMm.toDouble())
        obj.put("cornerRadiusMm", layout.cornerRadiusMm.toDouble())
        obj.put("showAccentBar", layout.showAccentBar)
        obj.put("showContactBlock", layout.showContactBlock)
        obj.put("showDottedLeaders", layout.showDottedLeaders)
        obj.put("showLogo", layout.showLogo)
        obj.put("logoSizeMm", layout.logoSizeMm.toDouble())
        obj.put("logoPosXFraction", layout.logoPosXFraction.toDouble())
        obj.put("logoPosYFraction", layout.logoPosYFraction.toDouble())
        obj.put("fontFamily", layout.fontFamily.name)
        obj.put("baseFontSizePt", layout.baseFontSizePt.toDouble())
        obj.put("lineSpacingFactor", layout.lineSpacingFactor.toDouble())
        obj.put("textAlign", layout.textAlign.name)
        obj.put("textBlockOffsetXFraction", layout.textBlockOffsetXFraction.toDouble())
        obj.put("textBlockOffsetYFraction", layout.textBlockOffsetYFraction.toDouble())

        val fieldsArr = JSONArray()
        layout.fields.sortedBy { it.order }.forEach { f ->
            val fo = JSONObject()
            fo.put("key", f.key.name)
            fo.put("visible", f.visible)
            fo.put("caption", f.caption)
            fo.put("order", f.order)
            fo.put("offsetXFraction", f.offsetXFraction.toDouble())
            fo.put("offsetYFraction", f.offsetYFraction.toDouble())
            fo.put("fontSizeScale", f.fontSizeScale.toDouble())
            fo.put("bold", f.bold)
            fieldsArr.put(fo)
        }
        obj.put("fields", fieldsArr)
        return obj.toString()
    }

    fun fromJson(json: String, fallbackType: LabelType): LabelLayoutConfig {
        return try {
            val obj = JSONObject(json)
            val fieldsArr = obj.optJSONArray("fields")
            val parsedFields = if (fieldsArr != null && fieldsArr.length() > 0) {
                buildList {
                    for (i in 0 until fieldsArr.length()) {
                        val fo = fieldsArr.getJSONObject(i)
                        val key = LabelFieldKey.fromName(fo.optString("key")) ?: continue
                        add(
                            FieldLayoutItem(
                                key = key,
                                visible = fo.optBoolean("visible", true),
                                caption = fo.optString("caption", key.defaultCaption(fallbackType)),
                                order = fo.optInt("order", i),
                                offsetXFraction = fo.optDouble("offsetXFraction", 0.0).toFloat(),
                                offsetYFraction = fo.optDouble("offsetYFraction", 0.0).toFloat(),
                                fontSizeScale = fo.optDouble("fontSizeScale", 1.0).toFloat(),
                                bold = fo.optBoolean("bold", false)
                            )
                        )
                    }
                }.ifEmpty { LabelLayoutConfig.defaultFieldsFor(fallbackType) }
            } else {
                LabelLayoutConfig.defaultFieldsFor(fallbackType)
            }

            LabelLayoutConfig(
                stylePreset = LabelStylePreset.fromName(obj.optString("stylePreset", LabelStylePreset.AMEX_CLASSIC.name)),
                widthMm = obj.optDouble("widthMm", 55.0).toFloat().coerceIn(15f, 200f),
                heightMm = obj.optDouble("heightMm", 25.0).toFloat().coerceIn(8f, 150f),
                marginLeftMm = obj.optDouble("marginLeftMm", 3.0).toFloat().coerceIn(0f, 20f),
                marginRightMm = obj.optDouble("marginRightMm", 3.0).toFloat().coerceIn(0f, 20f),
                marginTopMm = obj.optDouble("marginTopMm", 1.8).toFloat().coerceIn(0f, 20f),
                marginBottomMm = obj.optDouble("marginBottomMm", 1.8).toFloat().coerceIn(0f, 20f),
                showBorder = obj.optBoolean("showBorder", true),
                borderWidthMm = obj.optDouble("borderWidthMm", 0.65).toFloat().coerceIn(0.1f, 2.5f),
                cornerRadiusMm = obj.optDouble("cornerRadiusMm", 4.2).toFloat().coerceIn(0f, 12f),
                showAccentBar = obj.optBoolean("showAccentBar", false),
                showContactBlock = obj.optBoolean("showContactBlock", true),
                showDottedLeaders = obj.optBoolean("showDottedLeaders", true),
                showLogo = obj.optBoolean("showLogo", true),
                logoSizeMm = obj.optDouble("logoSizeMm", 14.0).toFloat().coerceIn(3f, 40f),
                logoPosXFraction = obj.optDouble("logoPosXFraction", 0.0).toFloat().coerceIn(-0.4f, 0.9f),
                logoPosYFraction = obj.optDouble("logoPosYFraction", 0.0).toFloat().coerceIn(-0.4f, 0.9f),
                fontFamily = LabelFontFamily.fromName(obj.optString("fontFamily")),
                baseFontSizePt = obj.optDouble("baseFontSizePt", 6.0).toFloat().coerceIn(2.5f, 18f),
                lineSpacingFactor = obj.optDouble("lineSpacingFactor", 1.25).toFloat().coerceIn(0.85f, 2.2f),
                textAlign = LabelTextAlign.fromName(obj.optString("textAlign")),
                textBlockOffsetXFraction = obj.optDouble("textBlockOffsetXFraction", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
                textBlockOffsetYFraction = obj.optDouble("textBlockOffsetYFraction", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
                fields = parsedFields.sortedBy { it.order }
            )
        } catch (_: Exception) {
            LabelLayoutConfig.defaultFor(fallbackType)
        }
    }
}
