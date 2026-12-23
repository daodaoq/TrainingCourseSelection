package cn.xuetu.auth.controller;

import cn.xuetu.auth.service.AvatarService;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/account/avatar")
public class AvatarController {
    private final AvatarService avatars;

    public AvatarController(AvatarService avatars) {
        this.avatars = avatars;
    }

    @PostMapping
    public Map<String, Boolean> upload(
            @RequestAttribute("studentId") long accountId,
            @RequestParam("file") MultipartFile file) {
        avatars.upload(accountId, file);
        return Map.of("success", true);
    }

    @GetMapping("/{version}")
    public ResponseEntity<byte[]> read(
            @RequestAttribute("studentId") long accountId, @PathVariable String version) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(avatars.read(accountId, version));
    }

    @DeleteMapping
    public Map<String, Boolean> remove(@RequestAttribute("studentId") long accountId) {
        avatars.remove(accountId);
        return Map.of("success", true);
    }
}
