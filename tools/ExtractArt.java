import java.nio.file.Files;
import java.nio.file.Path;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

/** Extract just the supplied illustration regions. Run with java tools/ExtractArt.java. */
class ExtractArt {
    static final Path out = Path.of("app/src/main/res/drawable-xxhdpi");
    static BufferedImage sheet;
    static void load(String name) throws Exception {
        sheet = ImageIO.read(Path.of("design-references", name + ".png").toFile());
        if (sheet.getWidth() != 1080 || sheet.getHeight() != 2400) throw new IllegalArgumentException(name);
    }
    static void art(String name, int x, int y, int right, int bottom) throws Exception {
        var region = sheet.getSubimage(x, y, right-x, bottom-y);
        ImageIO.write(region, "png", out.resolve("img_" + name + ".png").toFile());
    }
    public static void main(String... args) throws Exception {
        Files.createDirectories(out);
        load("01_welcome");
        art("logo_mark",270,240,380,370);
        art("welcome",146,1002,944,2118);
        load("03_learning_goals");
        String[] goals = {"job","travel","study","confidence","others"};
        for (int i=0; i<5; i++) {
            int y = 710 + 231*i;
            art("goal_"+goals[i],110,y,250,y+130);
        }
        load("04_onboarding_complete");
        art("all_set",220,795,925,1555);
        load("05_home_dashboard");
        art("home_hero",610,360,980,690);
        load("06_courses_lessons");
        art("course_folder",650,480,980,760);
        art("lesson_handshake",105,1010,249,1154);
        art("lesson_coffee",105,1256,249,1400);
        art("lesson_grammar",105,1502,249,1646);
        load("07_live_voice");
        art("ananya",297,769,783,1255);
        load("09_practice_challenges");
        art("practice_wave",650,300,980,540);
        load("10_stories_listening");
        art("story_station",60,258,1020,971);
        load("11_career_roleplay");
        art("roleplay_desk",63,261,1017,957);
        load("12_progress_dashboard");
        art("progress_laurel",810,264,1014,441);
        load("13_profile_settings");
        for (int i=0; i<6; i++) {
            int x = 174 + i*146 + i/2;
            if (i==3) art("avatar_4",120,327,318,525);
            else art("avatar_"+(i+1),x-52,696,x+52,800);
        }
    }
}
