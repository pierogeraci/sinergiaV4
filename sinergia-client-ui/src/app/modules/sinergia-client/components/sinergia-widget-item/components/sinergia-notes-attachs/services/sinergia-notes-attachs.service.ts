import { Injectable } from '@angular/core';

@Injectable()
export class SinergiaNotesAttachsService {

  /**
   * @constructor
   */
  constructor() { }

  /**
   * Returned icon associated file extension
   * @param {string} fileExtension
   * @return string
   */
  getIconFromExtension(fileExtension: string): string {
    switch (fileExtension) {
      case '.pdf':
        return 'picture_as_pdf';
      case '.jpg':
      case '.jpeg':
      case '.png':
        return 'insert_photo';
      case '.mp4':
      case '.avi':
      case '.mpeg':
      case '.mpg':
        return 'video_library';
      case '.m4a':
      case '.mp1':
      case '.mp2':
      case '.mp3':
      case '.flac':
      case '.wma ':
        return 'volume_up';
      case '.zip':
      case '.zipx':
      case '.7z':
      case '.rar':
      case '.gz':
      case '.iso':
        return 'archive';
      default:
        return 'insert_drive_file';
    }
  }
}
