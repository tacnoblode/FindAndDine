package com.howellkeatingfonseca.findanddine.data.model

sealed class RatingValidation {
    object Valid : RatingValidation()
    object MissingStars : RatingValidation()
    object FutureVisitDate : RatingValidation()
    object NoteTooLong : RatingValidation()
}
