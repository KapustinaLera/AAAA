package com.example.tracker

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import com.example.tracker.data.DayRecord
import com.example.tracker.utils.PreferencesManager
import com.example.tracker.viewmodel.TrackerViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

class AddRecordFragment : Fragment() {

    private val viewModel: TrackerViewModel by viewModels()
    private var recordIdToEdit: Int = 0

    private var currentPhotoUri: Uri? = null
    private var currentPhotoPath: String? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            currentPhotoUri = uri
            currentPhotoPath = uri.toString()
            view?.findViewById<ImageView>(R.id.ivPhoto)?.setImageURI(uri)
        }
    }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            currentPhotoUri?.let { uri ->
                currentPhotoPath = uri.toString()
                view?.findViewById<ImageView>(R.id.ivPhoto)?.setImageURI(uri)
            }
        }
    }

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) openCamera()
        else Toast.makeText(requireContext(), R.string.camera_permission_denied, Toast.LENGTH_SHORT).show()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_add_record, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvCravingLabel = view.findViewById<TextView>(R.id.tvCravingLabel)
        val sbCravingLevel = view.findViewById<SeekBar>(R.id.sbCravingLevel)
        val tvWellBeingLabel = view.findViewById<TextView>(R.id.tvWellBeingLabel)
        val sbWellBeing = view.findViewById<SeekBar>(R.id.sbWellBeing)
        val tvSleepLabel = view.findViewById<TextView>(R.id.tvSleepLabel)
        val sbSleepQuality = view.findViewById<SeekBar>(R.id.sbSleepQuality)

        val etMoneySpent = view.findViewById<EditText>(R.id.etMoneySpent)
        val etMood = view.findViewById<EditText>(R.id.etMood)
        val cbPhysicalActivity = view.findViewById<CheckBox>(R.id.cbPhysicalActivity)
        val etNotes = view.findViewById<EditText>(R.id.etNotes)
        val btnSave = view.findViewById<Button>(R.id.btnSave)

        val ivPhoto = view.findViewById<ImageView>(R.id.ivPhoto)
        val btnPickGallery = view.findViewById<Button>(R.id.btnPickGallery)
        val btnTakePhoto = view.findViewById<Button>(R.id.btnTakePhoto)

        val layoutSmoking = view.findViewById<LinearLayout>(R.id.layoutSmoking)
        val layoutAlcohol = view.findViewById<LinearLayout>(R.id.layoutAlcohol)
        val etSmokedAmount = view.findViewById<EditText>(R.id.etSmokedAmount)
        val etAlcoholAmount = view.findViewById<EditText>(R.id.etAlcoholAmount)

        val prefs = PreferencesManager(requireContext())
        val addictionType = prefs.getAddictionType()

        when (addictionType) {
            getString(R.string.type_smoking) -> layoutSmoking.isVisible = true
            getString(R.string.type_alcohol) -> layoutAlcohol.isVisible = true
            getString(R.string.type_both) -> {
                layoutSmoking.isVisible = true
                layoutAlcohol.isVisible = true
            }
        }

        sbCravingLevel.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvCravingLabel.text = getString(R.string.craving_label_format, progress + 1)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        sbWellBeing.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvWellBeingLabel.text = getString(R.string.well_being_label_format, progress + 1)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        sbSleepQuality.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvSleepLabel.text = getString(R.string.sleep_label_format, progress + 1)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnPickGallery.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        btnTakePhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                requestCameraPermission.launch(Manifest.permission.CAMERA)
            }
        }

        recordIdToEdit = arguments?.getInt(ARG_RECORD_ID, 0) ?: 0

        if (recordIdToEdit > 0) {
            viewLifecycleOwner.lifecycleScope.launch {
                val existingRecord = viewModel.getRecordById(recordIdToEdit)
                existingRecord?.let { r ->
                    sbCravingLevel.progress = r.cravingLevel - 1
                    sbWellBeing.progress = r.wellBeing - 1
                    sbSleepQuality.progress = r.sleepQuality - 1
                    etMoneySpent.setText(r.moneySpent.toString())
                    etMood.setText(r.mood)
                    cbPhysicalActivity.isChecked = r.physicalActivity
                    etNotes.setText(r.notes)

                    if (layoutSmoking.isVisible) etSmokedAmount.setText(r.amountSmoked.toString())
                    if (layoutAlcohol.isVisible) etAlcoholAmount.setText(r.amountDrunk.toString())

                    currentPhotoPath = r.photoPath
                    if (r.photoPath != null) {
                        ivPhoto.setImageURI(r.photoPath.toUri())
                    }
                }
            }
        }

        btnSave.setOnClickListener {
            val cravingLevel = sbCravingLevel.progress + 1
            val wellBeing = sbWellBeing.progress + 1
            val sleepQuality = sbSleepQuality.progress + 1
            val moneySpent = etMoneySpent.text.toString().toDoubleOrNull() ?: 0.0

            val smokedVal = etSmokedAmount.text.toString()
            val alcoholVal = etAlcoholAmount.text.toString()

            val isSmoking = addictionType == getString(R.string.type_smoking) || addictionType == getString(R.string.type_both)
            val isAlcohol = addictionType == getString(R.string.type_alcohol) || addictionType == getString(R.string.type_both)

            val amountSmoked = if (isSmoking) smokedVal.toIntOrNull() ?: 0 else 0
            val amountDrunk = if (isAlcohol) alcoholVal.toIntOrNull() ?: 0 else 0

            val defaultText = getString(R.string.mood_default)
            val consumedText = when (addictionType) {
                getString(R.string.type_smoking) ->
                    if (smokedVal.isNotEmpty()) getString(R.string.amount_smoked_format, smokedVal) else defaultText
                getString(R.string.type_alcohol) ->
                    if (alcoholVal.isNotEmpty()) getString(R.string.amount_drunk_format, alcoholVal) else defaultText
                getString(R.string.type_both) -> {
                    val parts = mutableListOf<String>()
                    if (smokedVal.isNotEmpty()) parts.add(getString(R.string.amount_smoked_full_format, smokedVal))
                    if (alcoholVal.isNotEmpty()) parts.add(getString(R.string.amount_drunk_full_format, alcoholVal))
                    if (parts.isNotEmpty()) parts.joinToString(", ") else defaultText
                }
                else -> defaultText
            }

            val record = DayRecord(
                id = recordIdToEdit,
                date = if (recordIdToEdit > 0) System.currentTimeMillis() else Calendar.getInstance().timeInMillis,
                cravingLevel = cravingLevel,
                consumedAmount = consumedText,
                amountSmoked = amountSmoked,
                amountDrunk = amountDrunk,
                moneySpent = moneySpent,
                wellBeing = wellBeing,
                mood = if (etMood.text.isNotEmpty()) etMood.text.toString() else defaultText,
                sleepQuality = sleepQuality,
                physicalActivity = cbPhysicalActivity.isChecked,
                notes = etNotes.text.toString(),
                photoPath = currentPhotoPath
            )

            if (recordIdToEdit > 0) {
                viewModel.updateRecord(record)
                Toast.makeText(requireContext(), R.string.record_updated, Toast.LENGTH_SHORT).show()
            } else {
                viewModel.insertRecord(record)
                Toast.makeText(requireContext(), R.string.record_saved, Toast.LENGTH_SHORT).show()
            }

            NavHostFragment.findNavController(this).popBackStack()
        }
    }

    private fun openCamera() {
        val photoFile = File(requireContext().cacheDir, "temp_photo_${System.currentTimeMillis()}.jpg")
        val photoUri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            photoFile
        )
        currentPhotoUri = photoUri
        takePicture.launch(photoUri)
    }

    companion object {
        private const val ARG_RECORD_ID = "recordId"
    }
}