import {Component, ElementRef, ViewChild} from '@angular/core';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaSettingsHttpService} from '../../services/sinergia-settings-http.service';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';

// models
import {ISubscriptionCollection, IUser} from '../../../../models';

// const
import {ACCEPTED_FORMAT_AVATAR, ERROR_MESSAGE_FORMAT_AVATAR_ACCEPTED, ERROR_MESSAGE_SIZE_78_PX, ERROR_MESSAGE_SIZE_ACCEPTED, MAX_SIZE_AVATAR} from "../../config/config";

@Component({
  selector: 'sinergia-widget-user-profile-settings',
  templateUrl: './sinergia-widget-user-profile-settings.component.html',
  styleUrls: ['./sinergia-widget-user-profile-settings.component.scss']
})
export class SinergiaWidgetUserProfileSettingsComponent{
  @ViewChild('inputFile', {static: false}) inputFile: ElementRef;
  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // variable boolean for control existing avatar
  hasProfileImage: boolean;
  // User
  user: IUser;
  // variable for initial user
  userInitials: string;
  // current language
  language: string;
  // avatar
  avatar: any;
  img: any;
  // spinner flag
  isLoading: boolean;

  /**
   * Sinergia widget user profile settings
   * @constructor
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaSettingsHttpService} zSettingsHttpSrv
   */
  constructor(private _zUtilitiesSrv: SinergiaUtilitiesService,
              private zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private zSettingsHttpSrv: SinergiaSettingsHttpService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // get user data
    this.getUser();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngOnDestroy(): void {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Get data user
   */
  getUser(): void {
    // set condition for view spinner
    this.isLoading = true;
    // select name  profile for linguage
    this.user = this._zStoreSrv.getAuth('user');
    this.img = 'data:image/gif;base64,' + this.user.image;
    this.hasProfileImage = !!this.user.image;
    // provide user initials if he has profile image
    if (!this.hasProfileImage) {
      this.userInitials = this._zUtilitiesSrv.initialNameSurname(this.user.firstName, this.user.surname);
    }
    // set condition stop spinner
    this.isLoading = false;
  }

  /**
   * Open window for upload new avatar
   */
  uploadFile(): void {
    this.inputFile.nativeElement.click();
  }

  /**
   * Upload avatar
   * @param event
   */
  uploadAvatar(event): void {
    this.avatar = null;
    this.isLoading = true;
    if (event.target.files[0].size > MAX_SIZE_AVATAR) {
     this._zUtilitiesSrv.viewSnackBar('error', ERROR_MESSAGE_SIZE_ACCEPTED);
    } else if(!ACCEPTED_FORMAT_AVATAR.includes(event.target.files[0].type)) {
     this._zUtilitiesSrv.viewSnackBar('error', ERROR_MESSAGE_FORMAT_AVATAR_ACCEPTED);
    } else {
      let img = new Image();
      let reader = new FileReader();

      img.src = window.URL.createObjectURL(event.target.files[0]);
      reader.readAsDataURL(event.target.files[0]);
      reader.onload = () => {
          const width = img.naturalWidth;
          const height = img.naturalHeight;

          window.URL.revokeObjectURL( img.src );
          console.log(width + '*' + height);
          if ( width > 78 || height > 78 ) {
            this._zUtilitiesSrv.viewSnackBar('error', ERROR_MESSAGE_SIZE_78_PX);
          }
          else {
            this.avatar = event.target.files[0];
            this.onFileChange(event);
          }
        this.isLoading = false;
      }
    }
  }

  /**
   * Method for view img upload from file system
   * @param {any} event
   */
  onFileChange(event: any): void {
    if (event.target.files && event.target.files[0]) {
      const reader = new FileReader();
      reader.onload = (e: any) => {
        // upload img
        this.user.image = e.target.result;
        this.img = this.user.image;
        this.hasProfileImage = !!this.user.image;
        // provide user initials if he has profile image
        if (!this.hasProfileImage) {
          this.userInitials = this._zUtilitiesSrv.initialNameSurname(this.user.firstName, this.user.surname);
        }
      };
      reader.readAsDataURL(event.target.files[0]);
    }
  }

  /**
   * Method for upload avatar
   * @param {MouseEvent} $event
   */
  sendAvatar($event: MouseEvent): void {
    if (!!this.avatar) {
      // set condition for view spinner
      this.isLoading = true;
      this.subscriptionCollection.getConfigUser =
        this.zSettingsHttpSrv.getUserAvatar(this.avatar)
          .subscribe(
            (response: IUser) => {
              this._zStoreSrv.setAuth('user', response);
              this.avatar = null;
              // set condition stop spinner
              this.isLoading = false;
            },
            error => {
              // set condition stop spinner
              this.isLoading = false;
            });
    }
  }
}
