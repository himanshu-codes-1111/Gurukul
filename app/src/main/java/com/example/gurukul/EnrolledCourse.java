package com.example.gurukul;

import android.os.Parcel;
import android.os.Parcelable;

public class EnrolledCourse implements Parcelable {
    private String courseName;
    private String instructorName;
    private String duration;
    private int imageResourceId;
    private String courseId;

    // Default constructor
    public EnrolledCourse() {
        // Empty constructor required for Firestore
    }

    // Constructor with courseId
    public EnrolledCourse(String courseName, String instructorName, String duration, String courseId) {
        this.courseName = courseName;
        this.instructorName = instructorName;
        this.duration = duration;
        this.courseId = courseId;
        this.imageResourceId = R.drawable.sampleimage; // Default image
    }

    // Constructor with image resource
    public EnrolledCourse(String courseName, String instructorName, String duration, int imageResourceId) {
        this.courseName = courseName;
        this.instructorName = instructorName;
        this.duration = duration;
        this.imageResourceId = imageResourceId;
    }

    // Getters and Setters
    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getInstructorName() {
        return instructorName;
    }

    public void setInstructorName(String instructorName) {
        this.instructorName = instructorName;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public int getImageResourceId() {
        return imageResourceId;
    }

    public void setImageResourceId(int imageResourceId) {
        this.imageResourceId = imageResourceId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    // Parcelable implementation to pass data between fragments
    protected EnrolledCourse(Parcel in) {
        courseName = in.readString();
        instructorName = in.readString();
        duration = in.readString();
        imageResourceId = in.readInt();
        courseId = in.readString();
    }

    public static final Creator<EnrolledCourse> CREATOR = new Creator<EnrolledCourse>() {
        @Override
        public EnrolledCourse createFromParcel(Parcel in) {
            return new EnrolledCourse(in);
        }

        @Override
        public EnrolledCourse[] newArray(int size) {
            return new EnrolledCourse[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(courseName);
        dest.writeString(instructorName);
        dest.writeString(duration);
        dest.writeInt(imageResourceId);
        dest.writeString(courseId);
    }
}