package com.tango.myapplication.fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.tango.myapplication.R

/**
 * コーヒーショップのホームページFragment
 */
class CoffeeShopFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_coffee_shop, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 注文ボタン
        view.findViewById<MaterialButton>(R.id.btn_order_now).setOnClickListener {
            Toast.makeText(requireContext(), "ご注文ありがとうございます！店頭でお待ちしております☕", Toast.LENGTH_LONG).show()
        }

        // 電話番号タップで発信
        view.findViewById<TextView>(R.id.tv_phone).setOnClickListener {
            val phone = getString(R.string.coffee_phone)
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
            startActivity(intent)
        }
    }
}
