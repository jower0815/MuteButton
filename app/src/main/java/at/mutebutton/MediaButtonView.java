package at.mutebutton;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.util.SparseArray;
import android.widget.ImageView;

/** Fits the visible artwork rather than the PNG's transparent canvas. */
public class MediaButtonView extends ImageView {
    private final SparseArray<RectF> artworkBounds = new SparseArray<>();
    private RectF visibleBounds;

    public MediaButtonView(Context context) {
        super(context);
        setScaleType(ScaleType.MATRIX);
    }

    @Override public void setImageResource(int resource) {
        super.setImageResource(resource);
        if (!(getDrawable() instanceof BitmapDrawable drawable)) return;
        visibleBounds = artworkBounds.get(resource);
        if (visibleBounds == null) {
            Bitmap bitmap = drawable.getBitmap();
            int width = bitmap.getWidth(), height = bitmap.getHeight();
            int[] pixels = new int[width * height];
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
            int[] rows = new int[height], columns = new int[width];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if ((pixels[y * width + x] >>> 24) >= 128) {
                        rows[y]++;
                        columns[x]++;
                    }
                }
            }
            // Ignore isolated generation specks outside the actual button.
            int left = 0, top = 0, right = width, bottom = height;
            while (left < right && columns[left] < Math.max(1, height / 50)) left++;
            while (right > left && columns[right - 1] < Math.max(1, height / 50)) right--;
            while (top < bottom && rows[top] < Math.max(1, width / 50)) top++;
            while (bottom > top && rows[bottom - 1] < Math.max(1, width / 50)) bottom--;
            if (left == right || top == bottom) {
                left = top = 0; right = width; bottom = height;
            }
            float sx = (float) drawable.getIntrinsicWidth() / width;
            float sy = (float) drawable.getIntrinsicHeight() / height;
            visibleBounds = new RectF(left * sx, top * sy, right * sx, bottom * sy);
            artworkBounds.put(resource, visibleBounds);
        }
        fitArtwork();
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        fitArtwork();
    }

    private void fitArtwork() {
        if (visibleBounds == null || getWidth() == 0 || getHeight() == 0) return;
        float inset = Math.min(getWidth(), getHeight()) * 0.04f;
        Matrix matrix = new Matrix();
        matrix.setRectToRect(visibleBounds,
                new RectF(inset, inset, getWidth() - inset, getHeight() - inset), Matrix.ScaleToFit.CENTER);
        setImageMatrix(matrix);
    }
}
