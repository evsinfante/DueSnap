package com.group10.duesnap

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.group10.duesnap.databinding.ActivityAboutBinding

/**
 * About screen: what DueSnap does and the members of Group 10.
 * Opened from the ⋮ menu on the home screen with the slide transition
 * from class (Week 4 Animation2DDemo, see res/transition/slide_transition.xml).
 */
class AboutActivity : AppCompatActivity() {
    lateinit var binding: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            // displayCutout() keeps the content clear of the camera hole in landscape
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Top bar with a back arrow, like the Add and Review screens.
        // The title comes from android:label in AndroidManifest.xml.
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    // Back arrow: slide back out to the home screen (same as the class demo's return button)
    override fun onSupportNavigateUp(): Boolean {
        finishAfterTransition()
        return true
    }
}
