package com.howellkeatingfonseca.findanddine.data.model

sealed class ValidationResult {
    object Success : ValidationResult()
    data class Error(val messageId: Int) : ValidationResult()
}
