# Own R8 rules. Compose and DataStore ship their own.

# Glance creates ActionCallback implementations by reflection (actionRunCallback<T>()),
# so R8 must keep their no-arg constructor. Without this, tapping the widget does nothing.
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    <init>();
}
