package com.example.gproject.ui.add

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.gproject.R
import com.example.gproject.databinding.FragmentAddBinding
import com.example.gproject.network.RetrofitClient
import com.example.gproject.ui.ingredient.IngredientViewModel
import com.example.gproject.data.toIngredient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.MultipartBody
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class AddFragment : Fragment() {

    private var _binding: FragmentAddBinding? = null
    private val binding get() = _binding!!

    private var photoFile: File? = null
    private var photoUri: Uri? = null

    // ✅ 액티비티 범위 ViewModel (재고와 공유)
    private val ingredientViewModel: IngredientViewModel by activityViewModels()

    /** 카메라 권한 요청 */
    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) openCamera()
            else Toast.makeText(requireContext(), "카메라 권한이 필요합니다.", Toast.LENGTH_SHORT).show()
        }

    /** 사진 촬영 런처 (미리 전달한 URI에 저장) */
    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && photoFile != null) {
                uploadImage(photoFile!!)
            } else {
                Toast.makeText(requireContext(), "촬영이 취소되었어요.", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        /** 스캔 버튼: 촬영 → 업로드 */
        binding.scanButton.setOnClickListener { ensureCameraThenCapture() }

        /** 폼 화면으로 이동(기존) */
        binding.directlyAddButton.setOnClickListener {
            findNavController().navigate(R.id.directlyAddButton)
        }
    }

    /** 권한 확인 후 카메라 열기 */
    private fun ensureCameraThenCapture() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) openCamera()
        else requestCameraPermission.launch(Manifest.permission.CAMERA)
    }

    /** 파일 준비 후 카메라 앱 실행 */
    private fun openCamera() {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.KOREA).format(Date())
        photoFile = File.createTempFile("IMG_${ts}_", ".jpg", requireContext().cacheDir)

        val authority = "${requireContext().packageName}.fileprovider"
        photoUri = FileProvider.getUriForFile(requireContext(), authority, photoFile!!)
        takePicture.launch(photoUri)
    }

    /** 서버로 업로드 → 결과를 재고에 업서트 */
    private fun uploadImage(file: File) {
        binding.progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val mediaType = "image/jpeg".toMediaTypeOrNull()
                val body = file.asRequestBody(mediaType)
                val part = MultipartBody.Part.createFormData("image", file.name, body)

                val result = withContext(Dispatchers.IO) {
                    RetrofitClient.api.parseIngredientImage(part, null) // API 키 없으면 null
                }

                // ✅ 서버 응답 → 도메인 변환 → 재고에 업서트(있으면 합치고 없으면 추가)
                val ing = result.toIngredient()
                ingredientViewModel.upsertIngredient(ing)

                binding.progressBar.visibility = View.GONE

                Toast.makeText(
                    requireContext(),
                    "추가됨: ${ing.name} (${ing.category}) x${ing.quantity}",
                    Toast.LENGTH_LONG
                ).show()

                // (선택) 재고 화면으로 바로 이동하고 싶으면:
                // findNavController().navigate(R.id.ingredientFragment)

            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                e.printStackTrace()
                Toast.makeText(requireContext(), "업로드 실패: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
