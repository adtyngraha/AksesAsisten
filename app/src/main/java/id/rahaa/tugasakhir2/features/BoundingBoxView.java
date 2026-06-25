package id.rahaa.tugasakhir2.features;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

public class BoundingBoxView extends View {
    private List<Detection> detections = new ArrayList<>();
    private int imageWidth = 1;
    private int imageHeight = 1;
    
    private final Paint boxPaint = new Paint();
    private final Paint textPaint = new Paint();
    private final Paint textBgPaint = new Paint();

    public BoundingBoxView(Context context, AttributeSet attrs) {
        super(context, attrs);
        
        boxPaint.setColor(Color.YELLOW);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(6.0f);
        
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(40.0f);
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setFakeBoldText(true);
        
        textBgPaint.setColor(Color.YELLOW);
        textBgPaint.setStyle(Paint.Style.FILL);
    }

    public void setResults(List<Detection> detections, int imageWidth, int imageHeight) {
        this.detections = detections;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        invalidate(); // Pemicu gambar ulang canvas
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (detections == null || detections.isEmpty()) return;

        // Hitung skala pencocokan dimensi gambar input kamera ke dimensi layar View
        float scaleX = (float) getWidth() / imageWidth;
        float scaleY = (float) getHeight() / imageHeight;

        for (Detection detection : detections) {
            RectF boundingBox = detection.getBoundingBox();
            
            // Map koordinat
            float left = boundingBox.left * scaleX;
            float top = boundingBox.top * scaleY;
            float right = boundingBox.right * scaleX;
            float bottom = boundingBox.bottom * scaleY;

            // Gambar kotak deteksi
            canvas.drawRect(left, top, right, bottom, boxPaint);

            // Gambar teks label & persentase akurasi jika ada
            if (!detection.getCategories().isEmpty()) {
                String label = detection.getCategories().get(0).getLabel();
                // Terjemahan instan sederhana untuk beberapa objek umum
                label = translateLabel(label);
                
                float score = detection.getCategories().get(0).getScore();
                String text = label + " " + String.format("%.0f%%", score * 100);
                
                // Gambar latar belakang teks agar terbaca jelas
                canvas.drawRect(left, top - 46, left + textPaint.measureText(text) + 16, top, textBgPaint);
                canvas.drawText(text, left + 8, top - 10, textPaint);
            }
        }
    }

    // Penerjemah bahasa inggris ke bahasa indonesia untuk objek umum COCO Dataset
    private String translateLabel(String englishLabel) {
        if (englishLabel == null) return "";
        switch (englishLabel.toLowerCase()) {
            case "person": return "Orang";
            case "bicycle": return "Sepeda";
            case "car": return "Mobil";
            case "motorcycle": return "Motor";
            case "airplane": return "Pesawat";
            case "bus": return "Bus";
            case "train": return "Kereta";
            case "truck": return "Truk";
            case "boat": return "Perahu / Kapal";
            case "traffic light": return "Lampu Lalu Lintas";
            case "fire hydrant": return "Pilar Pemadam Kebakaran";
            case "stop sign": return "Rambu Stop";
            case "parking meter": return "Meteran Parkir";
            case "bench": return "Bangku";
            case "bird": return "Burung";
            case "cat": return "Kucing";
            case "dog": return "Anjing";
            case "horse": return "Kuda";
            case "sheep": return "Domba";
            case "cow": return "Sapi";
            case "elephant": return "Gajah";
            case "bear": return "Beruang";
            case "zebra": return "Zebra";
            case "giraffe": return "Jerapah";
            case "backpack": return "Ransel";
            case "umbrella": return "Payung";
            case "handbag": return "Tas";
            case "tie": return "Dasi";
            case "suitcase": return "Koper / Pintu";
            case "frisbee": return "Frisbee";
            case "skis": return "Papan Ski";
            case "snowboard": return "Papan Seluncur Salju";
            case "sports ball": return "Bola";
            case "kite": return "Layang-layang";
            case "baseball bat": return "Pemukul Bisbol";
            case "baseball glove": return "Sarung Tangan Bisbol";
            case "skateboard": return "Skateboard";
            case "surfboard": return "Papan Seluncur";
            case "tennis racket": return "Raket Tenis";
            case "bottle": return "Botol";
            case "wine glass": return "Gelas";
            case "cup": return "Cangkir";
            case "fork": return "Garpu";
            case "knife": return "Pisau";
            case "spoon": return "Sendok";
            case "bowl": return "Mangkuk";
            case "banana": return "Pisang";
            case "apple": return "Apel";
            case "sandwich": return "Roti Lapis";
            case "orange": return "Jeruk";
            case "broccoli": return "Brokoli";
            case "carrot": return "Wortel";
            case "hot dog": return "Hot Dog";
            case "pizza": return "Pizza";
            case "donut": return "Donat";
            case "cake": return "Kue";
            case "chair": return "Kursi";
            case "couch": return "Sofa";
            case "potted plant": return "Pot Tanaman";
            case "bed": return "Kasur";
            case "dining table": return "Meja Makan";
            case "toilet": return "Toilet / Kipas";
            case "tv": return "Televisi";
            case "laptop": return "Laptop";
            case "mouse": return "Mouse";
            case "remote": return "Remot";
            case "keyboard": return "Papan Ketik";
            case "cell phone": return "Ponsel";
            case "microwave": return "Microwave";
            case "oven": return "Oven";
            case "toaster": return "Pemanggang Roti";
            case "sink": return "Wastafel";
            case "refrigerator": return "Kulkas / Pintu";
            case "book": return "Buku";
            case "clock": return "Jam / Kipas Bulat";
            case "vase": return "Vas";
            case "scissors": return "Gunting";
            case "teddy bear": return "Boneka Beruang";
            case "hair drier": return "Pengering Rambut";
            case "toothbrush": return "Sikat Gigi";
            default: return englishLabel;
        }
    }

}
