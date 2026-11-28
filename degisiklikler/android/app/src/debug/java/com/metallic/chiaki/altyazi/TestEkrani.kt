// SPDX-License-Identifier: LicenseRef-AGPL-3.0-only-OpenSSL

package com.metallic.chiaki.altyazi

import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewGroup
import android.widget.FrameLayout

/**
 * Sadece test derlemesinde: yayın yerine bir SurfaceView'a sahte bir oyun karesi çizilir, altyazı
 * motoru görüntüyü buradan, yayındaki gibi PixelCopy ile okur.
 */
class TestEkrani: Activity()
{
	lateinit var kok: FrameLayout
		private set
	lateinit var yuzey: SurfaceView
		private set

	/** Yüzey hazır olunca (ve her değişince) çizilecek kare */
	@Volatile var kare: Bitmap? = null
		set(value)
		{
			field = value
			ciz()
		}

	override fun onCreate(savedInstanceState: Bundle?)
	{
		super.onCreate(savedInstanceState)
		kok = FrameLayout(this)
		yuzey = SurfaceView(this)
		yuzey.holder.setFixedSize(1920, 1080)
		yuzey.holder.addCallback(object: SurfaceHolder.Callback
		{
			override fun surfaceCreated(holder: SurfaceHolder) = ciz()
			override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = ciz()
			override fun surfaceDestroyed(holder: SurfaceHolder) {}
		})
		kok.addView(yuzey, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
		setContentView(kok)
	}

	private fun ciz()
	{
		val k = kare ?: return
		if(!::yuzey.isInitialized || !yuzey.holder.surface.isValid)
			return
		val tuval = yuzey.holder.lockCanvas() ?: return
		tuval.drawBitmap(k, 0f, 0f, null)
		yuzey.holder.unlockCanvasAndPost(tuval)
	}
}
