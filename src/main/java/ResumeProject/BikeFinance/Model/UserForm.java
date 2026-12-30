package ResumeProject.BikeFinance.Model;


import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class UserForm {
    private String title;
    private MultipartFile RC;

    public String getTitle() {
        return title;
    }

    public MultipartFile getRC() {
        return RC;
    }

    public MultipartFile getOdoameter() {
        return Odoameter;
    }

    public MultipartFile getBikeVideo() {
        return bikeVideo;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    private MultipartFile Odoameter;
    private MultipartFile bikeVideo;
}
