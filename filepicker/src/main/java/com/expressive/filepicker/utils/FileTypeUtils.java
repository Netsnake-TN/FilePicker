package com.expressive.filepicker.utils;

import com.expressive.filepicker.R;
import java.io.File;
import java.util.Locale;

public class FileTypeUtils {

  public enum FileType {
    FOLDER,
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    ARCHIVE,
    CODE,
    PDF,
    SPREADSHEET,
    PRESENTATION,
    UNKNOWN
  }

  public static FileType getFileType(File file) {
    if (file.isDirectory()) {
      return FileType.FOLDER;
    }
    String name = file.getName().toLowerCase(Locale.getDefault());
    String extension = getFileExtension(name);
    if (extension.isEmpty()) {
      return FileType.UNKNOWN;
    }
    switch (extension) {
      case "7z":
      case "apk":
      case "bz2":
      case "deb":
      case "dmg":
      case "ear":
      case "gz":
      case "img":
      case "iso":
      case "jar":
      case "lz":
      case "lzma":
      case "pkg":
      case "rar":
      case "rpm":
      case "swb":
      case "tar":
      case "tbz2":
      case "tgz":
      case "txz":
      case "war":
      case "xz":
      case "z":
      case "zip":
      case "zipx":
        return FileType.ARCHIVE;
      case "aac":
      case "flac":
      case "m4a":
      case "mp3":
      case "ogg":
      case "opus":
      case "wav":
      case "wma":
        return FileType.AUDIO;
      case "bat":
      case "c":
      case "cpp":
      case "cs":
      case "css":
      case "dart":
      case "go":
      case "gradle":
      case "h":
      case "htm":
      case "html":
      case "java":
      case "js":
      case "json":
      case "kt":
      case "php":
      case "properties":
      case "py":
      case "rb":
      case "rs":
      case "sh":
      case "swift":
      case "ts":
      case "xml":
      case "yaml":
      case "yml":
        return FileType.CODE;
      case "azw":
      case "azw3":
      case "cfg":
      case "conf":
      case "doc":
      case "docx":
      case "epub":
      case "fb2":
      case "ibooks":
      case "ini":
      case "key":
      case "log":
      case "markdown":
      case "md":
      case "mdwn":
      case "mobi":
      case "numbers":
      case "odt":
      case "pages":
      case "rtf":
      case "text":
      case "txt":
        return FileType.DOCUMENT;
      case "bmp":
      case "gif":
      case "ico":
      case "jpeg":
      case "jpg":
      case "png":
      case "svg":
      case "tif":
      case "tiff":
      case "webp":
        return FileType.IMAGE;
      case "pdf":
        return FileType.PDF;
      case "odp":
      case "pot":
      case "potm":
      case "potx":
      case "pps":
      case "ppsx":
      case "ppt":
      case "pptm":
      case "pptx":
        return FileType.PRESENTATION;
      case "csv":
      case "ods":
      case "tsv":
      case "xls":
      case "xlsm":
      case "xlsx":
      case "xltm":
      case "xltx":
        return FileType.SPREADSHEET;
      case "3gp":
      case "avi":
      case "flv":
      case "m4v":
      case "mkv":
      case "mov":
      case "mp4":
      case "webm":
      case "wmv":
        return FileType.VIDEO;
      default:
        return FileType.UNKNOWN;
    }
  }

  public static String getFileExtension(String fileName) {
    int lastDotIndex = fileName.lastIndexOf(46);
    if (lastDotIndex > 0 && lastDotIndex < fileName.length() - 1) {
      return fileName.substring(lastDotIndex + 1);
    }
    return "";
  }

  public static int getFileTypeIcon(File file) {
    if (file.isDirectory()) {
      return R.drawable.outline_folder_24;
    }
    FileType type = getFileType(file);
    switch (type) {
      case FOLDER:
        return R.drawable.outline_folder_24;
      case IMAGE:
        return R.drawable.outline_image_24;
      case VIDEO:
        return R.drawable.outline_videocam_24;
      case AUDIO:
        return R.drawable.outline_audio_file_24;
      case DOCUMENT:
        return R.drawable.outline_description_24;
      case PDF:
        return R.drawable.outline_picture_as_pdf_24;
      case SPREADSHEET:
        return R.drawable.outline_table_chart_24;
      case PRESENTATION:
        return R.drawable.outline_slideshow_24;
      case ARCHIVE:
        String name = file.getName().toLowerCase(Locale.getDefault());
        if (name.endsWith(".apk")) {
          return R.drawable.outline_android_24;
        }
        if (name.endsWith(".swb")) {
          return R.drawable.ic_swb_fallback;
        }
        return R.drawable.outline_archive_24;
      case CODE:
        return R.drawable.outline_code_24;
      default:
        return R.drawable.outline_insert_drive_file_24;
    }
  }

  public static boolean isPreviewable(File file) {
    FileType type = getFileType(file);
    if (type == FileType.IMAGE) {
      String name = file.getName().toLowerCase(Locale.getDefault());
      return !name.endsWith(".svg");
    }
    return false;
  }

  public static String getFileTypeDescription(File file) {
    FileType type = getFileType(file);
    switch (type) {
      case FOLDER:
        return "Folder";
      case IMAGE:
        return "Image";
      case VIDEO:
        return "Video";
      case AUDIO:
        return "Audio";
      case DOCUMENT:
        return "Document";
      case PDF:
        return "PDF";
      case SPREADSHEET:
        return "Spreadsheet";
      case PRESENTATION:
        return "Presentation";
      case ARCHIVE:
        return "Archive";
      case CODE:
        return "Code";
      default:
        return "File";
    }
  }
}
