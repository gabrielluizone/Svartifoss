package com.svartifoss.snfell.view.actionlist

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.Gravity
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.PlayPlaylistShortcutAction
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.config.CustomIconStorage
import com.svartifoss.snfell.databinding.PopupActionEditorBinding
import com.svartifoss.snfell.music.ShortcutArtworkStore
import com.svartifoss.snfell.music.ShortcutCoverArt
import com.svartifoss.snfell.music.ShortcutCovers
import com.svartifoss.snfell.view.BuiltInIconPicker
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.actionconfigs.ActionConfigFragment
import com.svartifoss.snfell.view.buttonconfig.ActionPickerActivity
import com.matejdro.wearutils.miscutils.BitmapUtils
import com.svartifoss.snfell.view.SvtfsActivity
import dagger.android.AndroidInjection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ActionEditorActivity : SvtfsActivity() {

    companion object {
        const val EXTRA_ACTION = "Action"
        const val EXTRA_ACCENT = "Accent"
        const val EXTRA_DELETING = "Deleting"

        const val STATE_ACTION = "Action"

        private const val REQUEST_CODE_PICK_ACTION = 8764
        private const val REQUEST_CODE_PICK_ICON = 5991
    }

    @Inject
    lateinit var iconStorage: CustomIconStorage

    private lateinit var binding: PopupActionEditorBinding

    private var currentAction: PhoneAction? = null
    private var coverJob: Job? = null
    private val accent by lazy { intent.getIntExtra(EXTRA_ACCENT, SvtfsAccent.resolve(this)) }
    internal val accentInk by lazy { SvtfsAccent.contrastSafe(accent, PhoneTheme.background(this)) }

    override fun onCreate(savedInstanceState: Bundle?) {
        AndroidInjection.inject(this)
        super.onCreate(savedInstanceState)

        binding = PopupActionEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Keep the configuration fragment in the activity's content so Android can restore it.
        binding.root.clipSheetCorners()
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        val width = minOf(resources.displayMetrics.widthPixels, (600 * resources.displayMetrics.density).toInt())
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        setFinishOnTouchOutside(true)
        binding.deleteButton.isVisible = intent.hasExtra(EXTRA_ACTION)
        with(binding.coverHeader) {
            sheetHandle.isVisible = false
            sheetNameInput.setHint(R.string.action_text)
            sheetNameInput.editFrom(sheetNameEdit)
            sheetCover.contentDescription = getString(R.string.change_icon)
            sheetCover.setOnClickListener { swapIcon() }
        }

        val currentActionBundle: PersistableBundle? = if (savedInstanceState != null) {
            savedInstanceState.getParcelable(STATE_ACTION)
        } else {
            intent.getParcelableExtra(EXTRA_ACTION)
        }

        if (currentActionBundle != null) {
            currentAction = PhoneAction.deserialize(this, currentActionBundle)
        }


        // Only on a first start: recreated with the picker already open on top (a rotation, or
        // the process restored), this used to launch a second picker over the first.
        if (currentAction == null) {
            if (savedInstanceState == null) swapAction()
        } else {
            populateFields(restoring = savedInstanceState != null)
        }

        binding.swapButton.setOnClickListener { swapAction() }
        binding.deleteButton.setOnClickListener { delete() }
        binding.okButton.setOnClickListener { save() }
        binding.cancelButton.setOnClickListener { cancel() }

        applyCustomAccent()
    }

    private fun applyCustomAccent() {
        binding.coverHeader.sheetNameEdit.setColorFilter(accentInk)
        SvtfsAccent.applyToEditText(binding.coverHeader.sheetNameInput, accentInk)
        binding.swapButton.setTextColor(accentInk)
        binding.okButton.backgroundTintList = ColorStateList.valueOf(accent)
        binding.okButton.setTextColor(SvtfsAccent.foregroundFor(accent))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val currentAction = currentAction
        if (currentAction != null) {
            saveConfig(currentAction)
            outState.putParcelable(STATE_ACTION, currentAction.serialize())
        }

        super.onSaveInstanceState(outState)
    }

    private fun swapAction() {
        val startIntent = Intent(this, ActionPickerActivity::class.java)
        startIntent.putExtra(ActionPickerActivity.EXTRA_DISPLAY_NONE, false)
        startIntent.putExtra(ActionPickerActivity.EXTRA_ACCENT, accent)
        startIntent.putExtra(
                ActionPickerActivity.EXTRA_SURFACE,
                com.svartifoss.snfell.view.buttonconfig.ActionPickerSurface.WATCH_MENU.name)
        currentAction?.let {
            startIntent.putExtra(ActionPickerActivity.EXTRA_CURRENT_ACTION, it.serialize())
        }
        startActivityForResult(startIntent, REQUEST_CODE_PICK_ACTION)
    }

    fun cancel() {
        setResult(RESULT_CANCELED)
        finish()
    }

    private fun saveConfig(action: PhoneAction) {
        @Suppress("UNCHECKED_CAST")
        val config = supportFragmentManager.findFragmentById(R.id.action_config_fragment)
                as? ActionConfigFragment<PhoneAction>
        if (config?.view != null && action.configFragment?.isInstance(config) == true) config.save(action)
    }

    fun save() {
        val currentAction = currentAction
        if (currentAction == null) {
            cancel()
            return
        }

        val customTitle = binding.coverHeader.sheetNameInput.text.toString()
        if (customTitle.isBlank()) {
            // A cleared box is the way back to the action's own name.
            currentAction.customTitle = null
        } else if (customTitle != currentAction.title) {
            currentAction.customTitle = customTitle
        }

        saveConfig(currentAction)

        val returnIntent = Intent()
        returnIntent.putExtra(EXTRA_ACTION, currentAction.serialize())
        setResult(RESULT_OK, returnIntent)
        finish()
    }

    private fun delete() {
        val returnIntent = Intent()
        returnIntent.putExtra(EXTRA_DELETING, true)

        setResult(RESULT_OK, returnIntent)
        finish()
    }

    private fun swapIcon() {
        val action = currentAction ?: return
        BuiltInIconPicker.show(
                this,
                accent,
                BuiltInIconPicker.Now(iconStorage[action], action.iconTintable, action.iconInk,
                        restore = if (action.customIconUri == null && action.iconInk == null) null else ({
                            action.customIconUri = null
                            action.iconInk = null
                            showArtwork(action)
                        })),
                onChosen = { icon, ink ->
                    icon?.let { (uri, bitmap) ->
                        action.customIconUri = uri
                        iconStorage.setIcon(uri, bitmap)
                    }
                    action.iconInk = ink
                    showArtwork(action)
                },
                onGalleryRequested = { swapIconFromGallery() }
        )
    }

    private fun swapIconFromGallery() {
        // Android 13 stopped granting this one, and the picked picture comes with its own access.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            requestStoragePermission()
            return
        }

        try {
            var intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"

            intent = Intent.createChooser(intent, getString(R.string.icon_selection_title))

            startActivityForResult(intent, REQUEST_CODE_PICK_ICON)
        } catch (ignored: ActivityNotFoundException) {
            AlertDialog.Builder(this)
                    .setTitle(R.string.icon_selection_title)
                    .setMessage(R.string.icon_selection_no_icon_pack)
                    .setPositiveButton(android.R.string.ok, null)
                    .show()
                    .applySvtfsDialogStyling(accentInk)
        }
    }


    private fun requestStoragePermission() {
        AlertDialog.Builder(this)
                .setTitle(R.string.icon_selection_title)
                .setMessage(R.string.icon_selection_no_storage_permission)
                .setPositiveButton(android.R.string.ok, null)
                .setOnDismissListener {
                    ActivityCompat.requestPermissions(this,
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                            REQUEST_CODE_PICK_ACTION)
                }
                .show()
                .applySvtfsDialogStyling(accentInk)

    }


    private fun showArtwork(action: PhoneAction) {
        coverJob?.cancel()
        val banner = binding.coverHeader.sheetCover
        val cover = iconStorage.listCover(action)
        when {
            cover != null -> banner.setImageDrawable(cover)
            action.customIconUri != null && !action.iconTintable ->
                banner.setImageDrawable(iconStorage[action])
            else -> {
                val glow = action.iconInk.over(SvtfsAccent.contrastSafe(accent, Color.BLACK), Color.BLACK)
                banner.setImageBitmap(ShortcutCoverArt.action(iconStorage[action], glow, action.iconTintable))
            }
        }
        if (action !is PlayPlaylistShortcutAction || action.customIconUri != null) return
        // Keep a chosen picture. Otherwise upgrade the watch-sized thumbnail just like Saved shortcuts.
        coverJob = lifecycleScope.launch {
            val large = withContext(Dispatchers.IO) {
                if (ShortcutArtworkStore.getChosen(applicationContext, action.link) == null) {
                    ShortcutCovers.largeForLink(applicationContext, action.link)
                } else null
            }
            if (large != null) banner.setImageBitmap(large)
        }
    }

    private fun populateFields(restoring: Boolean = false) {
        val action = currentAction ?: return
        showArtwork(action)
        with(binding.coverHeader) {
            sheetNameInput.setText(action.title)
            sheetDetected.text = action.streamingShortcut?.subtitle
                    ?: getString(R.string.actions_watch_menu_section)
        }

        val existing = supportFragmentManager.findFragmentById(R.id.action_config_fragment)
        val configClass = action.configFragment
        if (configClass == null) {
            if (existing != null) supportFragmentManager.beginTransaction().remove(existing).commit()
            return
        }
        @Suppress("UNCHECKED_CAST")
        val config = if (restoring && configClass.isInstance(existing)) {
            existing as ActionConfigFragment<PhoneAction>
        } else {
            val fresh = configClass.getDeclaredConstructor().newInstance() as ActionConfigFragment<PhoneAction>
            supportFragmentManager.beginTransaction()
                    .replace(R.id.action_config_fragment, fresh)
                    .commit()
            fresh
        }
        config.load(action)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_CODE_PICK_ACTION) {
            if (data == null) {
                if (currentAction == null) {
                    cancel()
                }
                return
            }

            val currentActionBundle = data.getParcelableExtra<PersistableBundle>(
                    ActionPickerActivity.EXTRA_ACTION_BUNDLE)
            if (currentActionBundle != null) {
                currentAction = PhoneAction.deserialize(this, currentActionBundle)
            }

            if (currentAction == null) {
                cancel()
            } else {
                populateFields()
            }

            return
        } else if (requestCode == REQUEST_CODE_PICK_ICON && data != null) {
            val currentAction = currentAction ?: return

            // Some pickers answer with only a ClipData and no data URI.
            val iconUri = data.data ?: data.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                    ?: return
            val bitmap = BitmapUtils.getBitmap(BitmapUtils.getDrawableFromUri(this, iconUri)) ?: return

            currentAction.customIconUri = iconUri
            iconStorage.setIcon(iconUri, bitmap)
            showArtwork(currentAction)
        }

        super.onActivityResult(requestCode, resultCode, data)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (permissions.isNotEmpty() &&
                permissions[0] == Manifest.permission.READ_EXTERNAL_STORAGE &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            swapIconFromGallery()
        }
    }

}
