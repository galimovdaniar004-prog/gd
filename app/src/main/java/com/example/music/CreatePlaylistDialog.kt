package com.example.music.ui

import android.app.Dialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.music.R

class CreatePlaylistDialog : DialogFragment() {

    interface OnPlaylistCreatedListener {
        fun onPlaylistCreated(playlistName: String)
    }

    private var listener: OnPlaylistCreatedListener? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())
        val inflater = requireActivity().layoutInflater
        val view = inflater.inflate(R.layout.dialog_create_playlist, null)

        val editTextName = view.findViewById<EditText>(R.id.editTextPlaylistName)
        val buttonCreate = view.findViewById<Button>(R.id.buttonCreate)
        val buttonCancel = view.findViewById<Button>(R.id.buttonCancel)

        builder.setView(view)
        val dialog = builder.create()

        buttonCreate.setOnClickListener {
            val name = editTextName.text.toString().trim()

            if (name.isNotEmpty()) {
                val manager = PlaylistManager(requireContext())
                manager.createPlaylist(name)

                Toast.makeText(context, "Плейлист '$name' создан", Toast.LENGTH_SHORT).show()
                listener?.onPlaylistCreated(name)
                dialog.dismiss()
            } else {
                Toast.makeText(context, "Введите название", Toast.LENGTH_SHORT).show()
            }
        }

        buttonCancel.setOnClickListener {
            dialog.dismiss()
        }

        return dialog
    }

    fun setListener(listener: OnPlaylistCreatedListener) {
        this.listener = listener
    }
}