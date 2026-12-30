package ResumeProject.BikeFinance.Controller;


import ResumeProject.BikeFinance.Model.UserForm;
import ResumeProject.BikeFinance.Service.UserService;
import org.springframework.ui.Model;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;

@RestController
public class BikefinanceContoller {

    UserService userService;
    private final Path uploadDir = Paths.get("uploads");

    @PostMapping("/bowserApp")
    public Model useForm(Model model){

        return model;
    }

    @GetMapping("/existing")
    public ModelAndView getExisting(@ModelAttribute(mediaForm) UserForm userForm) throws Exception{
        MultipartFile rc = userForm.getRC();
        MultipartFile od = userForm.getOdoameter();
        MultipartFile bikeVideo = userForm.getBikeVideo();

        Files.createDirectories(uploadDir);
        String savedRC = saveFile(rc);
        String savedOd = saveFile(od);
        String savedBikeVideo = saveFile(bikeVideo);




        ModelAndView mav = new ModelAndView("userform");
        mav.addObject("title",userForm.getTitle());
        mav.addObject("RC",userForm);
        return mav;
    }

    private String saveFile(MultipartFile file) throws IOException {
        String originalName = file.getOriginalFilename();
        String safeName = (originalName != null) ? Paths.get(originalName).getFileName().toString() : "file";
        String filename = UUID.randomUUID() + "_" + safeName;

        Files.copy(file.getInputStream(), uploadDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        return filename;
    }
}
