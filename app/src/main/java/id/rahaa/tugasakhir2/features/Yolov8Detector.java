package id.rahaa.tugasakhir2.features;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.RectF;
import org.tensorflow.lite.Interpreter;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class Yolov8Detector {
    private final Interpreter interpreter;
    private final List<String> labels = new ArrayList<>();
    
    private static final int INPUT_SIZE = 640;
    private static final float SCORE_THRESHOLD = 0.35f;
    private static final float IOU_THRESHOLD = 0.45f;

    private Yolov8Detector(Interpreter interpreter, List<String> labels) {
        this.interpreter = interpreter;
        this.labels.addAll(labels);
    }

    public static Yolov8Detector create(Context context, String modelPath, String labelPath) throws IOException {
        // 1. Load labels
        List<String> labels = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(context.getAssets().open(labelPath)))) {
            String line;
            while ((line = reader.readLine()) != null) {
                labels.add(line.trim());
            }
        }

        // 2. Load model
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(4);
        options.setUseXNNPACK(true);
        Interpreter interpreter = new Interpreter(loadModelFile(context, modelPath), options);

        return new Yolov8Detector(interpreter, labels);
    }

    private static ByteBuffer loadModelFile(Context context, String modelPath) throws IOException {
        AssetFileDescriptor fileDescriptor = context.getAssets().openFd(modelPath);
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    public List<Detection> detect(Bitmap bitmap) {
        if (bitmap == null) return Collections.emptyList();

        int originalWidth = bitmap.getWidth();
        int originalHeight = bitmap.getHeight();

        // 1. Preprocess: Resize bitmap & normalize to ByteBuffer
        Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true);
        ByteBuffer inputBuffer = ByteBuffer.allocateDirect(1 * INPUT_SIZE * INPUT_SIZE * 3 * 4);
        inputBuffer.order(ByteOrder.nativeOrder());

        int[] intValues = new int[INPUT_SIZE * INPUT_SIZE];
        resizedBitmap.getPixels(intValues, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE);

        inputBuffer.rewind();
        for (int pixelValue : intValues) {
            inputBuffer.putFloat(((pixelValue >> 16) & 0xFF) / 255.0f);
            inputBuffer.putFloat(((pixelValue >> 8) & 0xFF) / 255.0f);
            inputBuffer.putFloat((pixelValue & 0xFF) / 255.0f);
        }

        // 2. Output buffer: [1, 605, 8400]
        float[][][] output = new float[1][605][8400];

        // 3. Run inference
        interpreter.run(inputBuffer, output);

        // 4. Postprocess
        List<Detection> candidates = new ArrayList<>();
        
        // output[0] has shape [605][8400]
        // 605 elements: 4 box coords + 601 class scores
        for (int i = 0; i < 8400; i++) {
            // Find class with max score
            float maxScore = -1.0f;
            int classId = -1;
            for (int c = 0; c < 601; c++) {
                float score = output[0][c + 4][i];
                if (score > maxScore) {
                    maxScore = score;
                    classId = c;
                }
            }

            if (maxScore > SCORE_THRESHOLD) {
                float cx = output[0][0][i];
                float cy = output[0][1][i];
                float w = output[0][2][i];
                float h = output[0][3][i];

                // Convert center coordinates to left, top, right, bottom (relative to 640x640)
                float left = cx - w / 2.0f;
                float top = cy - h / 2.0f;
                float right = cx + w / 2.0f;
                float bottom = cy + h / 2.0f;

                // Clamp coordinates to [0, INPUT_SIZE]
                left = Math.max(0, Math.min(INPUT_SIZE, left));
                top = Math.max(0, Math.min(INPUT_SIZE, top));
                right = Math.max(0, Math.min(INPUT_SIZE, right));
                bottom = Math.max(0, Math.min(INPUT_SIZE, bottom));

                // Scale back to original image size
                float origLeft = left * originalWidth / INPUT_SIZE;
                float origTop = top * originalHeight / INPUT_SIZE;
                float origRight = right * originalWidth / INPUT_SIZE;
                float origBottom = bottom * originalHeight / INPUT_SIZE;

                RectF boundingBox = new RectF(origLeft, origTop, origRight, origBottom);
                String label = (classId >= 0 && classId < labels.size()) ? labels.get(classId) : "Unknown";

                List<Detection.Category> categories = new ArrayList<>();
                categories.add(new Detection.Category(label, maxScore));

                candidates.add(new Detection(boundingBox, categories));
            }
        }

        // 5. Apply Non-Maximum Suppression (NMS)
        return applyNMS(candidates);
    }

    private List<Detection> applyNMS(List<Detection> candidates) {
        if (candidates.isEmpty()) return candidates;

        // Sort by score descending
        Collections.sort(candidates, new Comparator<Detection>() {
            @Override
            public int compare(Detection d1, Detection d2) {
                return Float.compare(d2.getCategories().get(0).getScore(), d1.getCategories().get(0).getScore());
            }
        });

        List<Detection> selected = new ArrayList<>();
        boolean[] active = new boolean[candidates.size()];
        for (int i = 0; i < active.length; i++) {
            active[i] = true;
        }

        for (int i = 0; i < candidates.size(); i++) {
            if (!active[i]) continue;

            Detection d1 = candidates.get(i);
            selected.add(d1);

            for (int j = i + 1; j < candidates.size(); j++) {
                if (!active[j]) continue;

                Detection d2 = candidates.get(j);
                if (d1.getCategories().get(0).getLabel().equals(d2.getCategories().get(0).getLabel())) {
                    if (boxIoU(d1.getBoundingBox(), d2.getBoundingBox()) > IOU_THRESHOLD) {
                        active[j] = false;
                    }
                }
            }
        }

        return selected;
    }

    private float boxIoU(RectF box1, RectF box2) {
        float intersectionLeft = Math.max(box1.left, box2.left);
        float intersectionTop = Math.max(box1.top, box2.top);
        float intersectionRight = Math.min(box1.right, box2.right);
        float intersectionBottom = Math.min(box1.bottom, box2.bottom);

        if (intersectionLeft >= intersectionRight || intersectionTop >= intersectionBottom) {
            return 0.0f;
        }

        float intersectionArea = (intersectionRight - intersectionLeft) * (intersectionBottom - intersectionTop);
        float box1Area = (box1.right - box1.left) * (box1.bottom - box1.top);
        float box2Area = (box2.right - box2.left) * (box2.bottom - box2.top);

        return intersectionArea / (box1Area + box2Area - intersectionArea);
    }

    public void close() {
        interpreter.close();
    }
}
