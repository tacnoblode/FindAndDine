package com.howellkeatingfonseca.findanddine.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService

// True if the phone is connected to a network that can reach the internet
fun isOnline(context: Context): Boolean {
    val manager = context.getSystemService<ConnectivityManager>() ?: return false
    val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
