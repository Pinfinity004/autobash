package com.pratik.imagetap;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;

final class CropView extends View {
    final Bitmap bitmap; final CropGeometry geometry;
    // Store the rectangle in original pixels; zoom never resizes the saved crop.
    final RectF selection=new RectF(),beforeGesture=new RectF();
    final Paint paint=new Paint(3); final ScaleGestureDetector pinch;
    float startX,startY,lastX,lastY,focusX,focusY;
    boolean panMode,multiTouch,drawing;
    Runnable selectionFinished;
    List<RegionRules.Region> regions=Collections.emptyList();
    void setRegions(List<RegionRules.Region> value){regions=new ArrayList<>(value);invalidate();}
    CropView(Context c,Bitmap b){
        super(c);bitmap=b;geometry=new CropGeometry(b.getWidth(),b.getHeight());setBackgroundColor(0xff17212c);
        pinch=new ScaleGestureDetector(c,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            @Override public boolean onScale(ScaleGestureDetector d){geometry.zoom(d.getScaleFactor(),d.getFocusX(),d.getFocusY());invalidate();return true;}
        });
        pinch.setQuickScaleEnabled(false);
    }
    void setPanMode(boolean on){panMode=on;drawing=false;}
    void zoom(float factor){geometry.zoom(factor,getWidth()/2f,getHeight()/2f);invalidate();}
    void resetView(){geometry.reset();invalidate();}
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){geometry.resize(w,h);}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        RectF display=new RectF(geometry.tx,geometry.ty,geometry.screenX(bitmap.getWidth()),geometry.screenY(bitmap.getHeight()));
        c.drawBitmap(bitmap,null,display,paint);
        int number=0;
        for(RegionRules.Region region:regions){
            number++;RectF r=new RectF(geometry.screenX(region.left*bitmap.getWidth()),geometry.screenY(region.top*bitmap.getHeight()),geometry.screenX(region.right*bitmap.getWidth()),geometry.screenY(region.bottom*bitmap.getHeight()));
            paint.setColor(region.excluded?0x55ff3333:0x33487dff);c.drawRect(r,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2*getResources().getDisplayMetrics().density);paint.setColor(region.excluded?0xffff6666:0xff82b7ff);c.drawRect(r,paint);paint.setStyle(Paint.Style.FILL);
            float size=14*getResources().getDisplayMetrics().scaledDensity;paint.setTextSize(size);String label="Area "+number+" · "+(region.excluded?"DO NOT SCAN":region.accuracy+"%");
            float x=Math.max(4,r.left+5),y=Math.max(size+4,r.top+size+4);paint.setColor(0xdd122c45);c.drawRect(x-3,y-size,x+paint.measureText(label)+5,y+5,paint);paint.setColor(Color.WHITE);c.drawText(label,x,y,paint);
        }
        if(!selection.isEmpty()){
            RectF r=new RectF(geometry.screenX(selection.left),geometry.screenY(selection.top),geometry.screenX(selection.right),geometry.screenY(selection.bottom));
            paint.setColor(0x3340ffbd);c.drawRect(r,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3*getResources().getDisplayMetrics().density);paint.setColor(0xff00e6bb);c.drawRect(r,paint);paint.setStyle(Paint.Style.FILL);
        }
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            getParent().requestDisallowInterceptTouchEvent(true);beforeGesture.set(selection);multiTouch=false;drawing=!panMode;
            startX=geometry.imageX(e.getX());startY=geometry.imageY(e.getY());lastX=e.getX();lastY=e.getY();
        }
        if(action==MotionEvent.ACTION_POINTER_DOWN){
            if(!multiTouch){selection.set(beforeGesture);drawing=false;}
            multiTouch=true;focusX=(e.getX(0)+e.getX(1))/2;focusY=(e.getY(0)+e.getY(1))/2;
        }
        pinch.onTouchEvent(e);
        if(action==MotionEvent.ACTION_MOVE){
            if(e.getPointerCount()>=2){
                float x=(e.getX(0)+e.getX(1))/2,y=(e.getY(0)+e.getY(1))/2;
                geometry.pan(x-focusX,y-focusY);focusX=x;focusY=y;
            }else if(!multiTouch){
                if(panMode)geometry.pan(e.getX()-lastX,e.getY()-lastY);
                else if(drawing){float x=geometry.imageX(e.getX()),y=geometry.imageY(e.getY());selection.set(Math.min(x,startX),Math.min(y,startY),Math.max(x,startX),Math.max(y,startY));}
                lastX=e.getX();lastY=e.getY();
            }
        }
        if(action==MotionEvent.ACTION_UP){boolean selected=drawing&&!multiTouch&&!selection.isEmpty();drawing=false;getParent().requestDisallowInterceptTouchEvent(false);performClick();if(selected&&selectionFinished!=null)selectionFinished.run();}
        if(action==MotionEvent.ACTION_CANCEL){selection.set(beforeGesture);drawing=false;multiTouch=false;getParent().requestDisallowInterceptTouchEvent(false);}
        invalidate();return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    Bitmap crop(){
        RectF r=selection.isEmpty()?new RectF(0,0,bitmap.getWidth(),bitmap.getHeight()):selection;
        int x=Math.max(0,(int)Math.floor(r.left)),y=Math.max(0,(int)Math.floor(r.top));
        int w=Math.min(bitmap.getWidth()-x,(int)Math.ceil(r.right)-x),h=Math.min(bitmap.getHeight()-y,(int)Math.ceil(r.bottom)-y);
        if(w<24||h<24)throw new IllegalArgumentException("Select an area at least 24 × 24 original pixels.");
        if(w>1200||h>1200)throw new IllegalArgumentException("Crop a smaller icon or button, under 1200 × 1200 pixels.");
        return Bitmap.createBitmap(bitmap,x,y,w,h);
    }
}
