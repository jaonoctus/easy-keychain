# Room creates the generated *_Impl database classes by reflection through their default
# constructor. The rule shipped with the Room version WorkManager pulls in only keeps the class,
# and R8 in full mode (the default) then removes the constructor it sees no caller for:
#   java.lang.RuntimeException: Failed to create an instance of class androidx.work.impl.WorkDatabase
# which crashed the release build on startup, in WorkManager's initializer.
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Android calls these hidden methods when it writes styled text to a Parcel, for example for an
# accessibility service. They are not in the SDK, so R8 does not see that they override anything and
# renames them, which crashes the app with an AbstractMethodError.
-keepclassmembers class * implements android.text.ParcelableSpan {
    int getSpanTypeIdInternal();
    void writeToParcelInternal(android.os.Parcel, int);
}
