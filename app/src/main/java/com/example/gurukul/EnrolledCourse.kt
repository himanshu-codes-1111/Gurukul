package com.example.gurukul

import android.os.Parcel
import android.os.Parcelable

data class EnrolledCourse(
    var courseName: String? = null,
    var instructorName: String? = null,
    var duration: String? = null,
    var imageResourceId: Int = R.drawable.sampleimage,
    var courseId: String? = null
) : Parcelable {

    constructor(
        courseName: String,
        instructorName: String,
        duration: String,
        courseId: String
    ) : this(courseName, instructorName, duration, R.drawable.sampleimage, courseId)

    constructor(
        courseName: String,
        instructorName: String,
        duration: String,
        imageResourceId: Int
    ) : this(courseName, instructorName, duration, imageResourceId, null)

    private constructor(parcel: Parcel) : this(
        parcel.readString(),
        parcel.readString(),
        parcel.readString(),
        parcel.readInt(),
        parcel.readString()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(courseName)
        parcel.writeString(instructorName)
        parcel.writeString(duration)
        parcel.writeInt(imageResourceId)
        parcel.writeString(courseId)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<EnrolledCourse> {
        override fun createFromParcel(parcel: Parcel): EnrolledCourse {
            return EnrolledCourse(parcel)
        }

        override fun newArray(size: Int): Array<EnrolledCourse?> {
            return arrayOfNulls(size)
        }
    }
}
