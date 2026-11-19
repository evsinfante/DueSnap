package com.group10.duesnap.ui.scan

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.group10.duesnap.R
import com.group10.duesnap.databinding.FragmentAddBinding
import com.group10.duesnap.ui.common.collectWhenStarted
import com.group10.duesnap.util.SampleData
import java.io.File

/** Paste text, take a photo, or pick an image -> ML Kit finds the due dates. */
class AddFragment : Fragment() {

    private var _binding: FragmentAddBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ScanViewModel by activityViewModels()
    private var pendingPhotoUri: Uri? = null

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingPhotoUri
        if (saved && uri != null) viewModel.findInImage(uri)
    }

    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.findInImage(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingPhotoUri = savedInstanceState?.getString(KEY_PHOTO_URI)?.let(Uri::parse)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonSample.setOnClickListener {
            binding.inputText.setText(SampleData.courseOutline())
        }

        binding.buttonFind.setOnClickListener {
            val text = binding.inputText.text?.toString().orEmpty()
            if (text.isBlank()) {
                binding.inputLayout.error = getString(R.string.error_empty_text)
            } else {
                binding.inputLayout.error = null
                viewModel.findInText(text)
            }
        }

        binding.buttonCamera.setOnClickListener { launchCamera() }

        binding.buttonGallery.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        collectWhenStarted(viewModel.uiState) { state ->
            binding.progress.isVisible = state.isLoading
            listOf(binding.buttonFind, binding.buttonCamera, binding.buttonGallery, binding.buttonSample)
                .forEach { it.isEnabled = !state.isLoading }

            val status = state.error ?: state.message
            binding.textStatus.isVisible = !status.isNullOrBlank()
            binding.textStatus.text = status
            binding.textStatus.setTextColor(
                ContextCompat.getColor(requireContext(), if (state.error != null) R.color.due_overdue else R.color.due_later)
            )
        }

        collectWhenStarted(viewModel.events) { event ->
            when (event) {
                is ScanEvent.TextRecognized -> binding.inputText.setText(event.text)
                is ScanEvent.ShowMessage -> Snackbar.make(binding.root, event.message, Snackbar.LENGTH_LONG).show()
                ScanEvent.OpenReview -> {
                    if (findNavController().currentDestination?.id == R.id.addFragment) {
                        findNavController().navigate(R.id.action_add_to_review)
                    }
                }
                is ScanEvent.Saved -> Unit   // handled by ReviewFragment
            }
        }
    }

    private fun launchCamera() {
        val context = requireContext()
        val dir = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File(dir, "outline_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingPhotoUri = uri
        try {
            takePicture.launch(uri)
        } catch (e: ActivityNotFoundException) {
            Snackbar.make(binding.root, R.string.no_camera, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingPhotoUri?.let { outState.putString(KEY_PHOTO_URI, it.toString()) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val KEY_PHOTO_URI = "pending_photo_uri"
    }
}
