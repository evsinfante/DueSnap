package com.group10.duesnap.ui.common

import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.group10.duesnap.R
import com.group10.duesnap.data.Deadline
import com.group10.duesnap.databinding.DialogEditDeadlineBinding
import com.group10.duesnap.util.DateUtils

/** Dialog to add a deadline by hand, or edit an existing one. */
object DeadlineDialog {

    fun show(fragment: Fragment, existing: Deadline?, onSave: (Deadline) -> Unit) {
        val context = fragment.requireContext()
        val binding = DialogEditDeadlineBinding.inflate(fragment.layoutInflater)

        var dueMillis = existing?.dueMillis
            ?: DateUtils.endOfDay(System.currentTimeMillis() + 7 * DateUtils.DAY_MS)

        binding.inputCourse.setText(existing?.course.orEmpty())
        binding.inputTask.setText(existing?.task.orEmpty())
        binding.inputRemind.setText((existing?.remindDaysBefore ?: 2).toString())
        binding.buttonDate.text = DateUtils.formatDateTime(dueMillis)
        binding.buttonDate.setOnClickListener {
            showDateTimePicker(context, dueMillis) { picked ->
                dueMillis = picked
                binding.buttonDate.text = DateUtils.formatDateTime(picked)
            }
        }

        MaterialAlertDialogBuilder(context)
            .setTitle(if (existing == null) R.string.add_deadline else R.string.edit_deadline)
            .setView(binding.root)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                val task = binding.inputTask.text?.toString()?.trim().orEmpty()
                if (task.isEmpty()) {
                    Toast.makeText(context, R.string.error_task_required, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val course = binding.inputCourse.text?.toString()?.trim().orEmpty()
                val remind = binding.inputRemind.text?.toString()?.toIntOrNull()?.coerceIn(0, 30) ?: 2

                val result = existing?.copy(course = course, task = task, dueMillis = dueMillis, remindDaysBefore = remind)
                    ?: Deadline(course = course, task = task, dueMillis = dueMillis, remindDaysBefore = remind)
                onSave(result)
            }
            .show()
    }
}
