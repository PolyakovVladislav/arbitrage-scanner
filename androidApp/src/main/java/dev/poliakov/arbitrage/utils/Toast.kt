package dev.poliakov.arbitrage.utils

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

/**
 * Created by Vladislav Polyakov email(polyakov.vladislav94@gmail.com) on 15.09.2023.
 */

@Composable
fun toast(text: String) {
    makeToast(LocalContext.current, text, Toast.LENGTH_SHORT)
}

@Composable
fun longToast(text: String) {
    makeToast(LocalContext.current, text, Toast.LENGTH_LONG)
}

@Composable
fun toast(resId: Int) {
    makeToast(LocalContext.current, stringResource(resId), Toast.LENGTH_SHORT)
}

@Composable
fun longToast(resId: Int) {
    makeToast(LocalContext.current, stringResource(resId), Toast.LENGTH_LONG)
}

fun toast(context: Context, text: String) {
    makeToast(context, text, Toast.LENGTH_SHORT)
}

fun longToast(context: Context, text: String) {
    makeToast(context, text, Toast.LENGTH_LONG)
}

fun toast(context: Context, resId: Int) {
    makeToast(context, context.getString(resId), Toast.LENGTH_SHORT)
}

fun longToast(context: Context, resId: Int) {
    makeToast(context, context.getString(resId), Toast.LENGTH_LONG)
}

private fun makeToast(context: Context, text: String, length: Int) {
    Toast.makeText(
        context,
        text,
        length
    ).show()
}


