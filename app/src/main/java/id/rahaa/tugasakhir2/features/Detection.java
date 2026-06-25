package id.rahaa.tugasakhir2.features;

import android.graphics.RectF;
import java.util.List;

public class Detection {
    private final RectF boundingBox;
    private final List<Category> categories;

    public Detection(RectF boundingBox, List<Category> categories) {
        this.boundingBox = boundingBox;
        this.categories = categories;
    }

    public RectF getBoundingBox() {
        return boundingBox;
    }

    public List<Category> getCategories() {
        return categories;
    }

    public static class Category {
        private final String label;
        private final float score;

        public Category(String label, float score) {
            this.label = label;
            this.score = score;
        }

        public String getLabel() {
            return label;
        }

        public float getScore() {
            return score;
        }
    }
}
