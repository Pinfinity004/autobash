package com.pratik.imagetap;
import android.content.Context;import android.widget.ToggleButton;import android.view.MotionEvent;
final class ActiveToggle extends ToggleButton {
 boolean userChange;
 ActiveToggle(Context c){super(c);}
 @Override public boolean performClick(){boolean old=userChange;userChange=true;try{return super.performClick();}finally{userChange=old;}}
 @Override public boolean onTouchEvent(MotionEvent e){boolean old=userChange;userChange=true;try{return super.onTouchEvent(e);}finally{userChange=old;}}
 @Override public void setChecked(boolean checked){boolean before=isChecked();super.setChecked(checked);if(userChange&&before!=isChecked())Ui.haptic(this,isChecked());}
 @Override protected void drawableStateChanged(){super.drawableStateChanged();Ui.activeGlow(this,isChecked());}
}
