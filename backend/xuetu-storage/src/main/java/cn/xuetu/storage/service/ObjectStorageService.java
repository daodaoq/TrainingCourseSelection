package cn.xuetu.storage.service;

import cn.xuetu.common.dto.PageQuery;
import cn.xuetu.common.dto.PageResult;
import cn.xuetu.storage.dto.FileDownload;
import cn.xuetu.storage.dto.StoredFileView;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

public interface ObjectStorageService {
    String RESOURCE = "RESOURCE";
    String KNOWLEDGE_IMPORT = "KNOWLEDGE_IMPORT";

    StoredFileView archive(long ownerId, String purpose, MultipartFile file);

    PageResult<StoredFileView> files(long ownerId, String keyword, String purpose, PageQuery page);

    FileDownload download(long ownerId, long fileId);

    void deleteResource(long ownerId, long fileId);

    void discardImport(long ownerId, long fileId);

    Map<String, Object> status();
}
