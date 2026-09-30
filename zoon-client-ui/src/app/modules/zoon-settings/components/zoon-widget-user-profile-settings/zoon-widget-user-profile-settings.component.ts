import {Component, ElementRef, ViewChild} from '@angular/core';

// services
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../../zoon-common/services/zoon-utilities.service';
import {ZoonSettingsHttpService} from '../../services/zoon-settings-http.service';
import {ZoonStoreService} from '../../../../services/zoon-store.service';

// models
import {ISubscriptionCollection, IUser} from '../../../../models';

// const
import {ACCEPTED_FORMAT_AVATAR, ERROR_MESSAGE_FORMAT_AVATAR_ACCEPTED, ERROR_MESSAGE_SIZE_78_PX, ERROR_MESSAGE_SIZE_ACCEPTED, MAX_SIZE_AVATAR} from "../../config/config";

@Component({
  selector: 'zoon-widget-user-profile-settings',
  templateUrl: './zoon-widget-user-profile-settings.component.html',
  styleUrls: ['./zoon-widget-user-profile-settings.component.scss']
})
export class ZoonWidgetUserProfileSettingsComponent{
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
   * Zoon widget user profile settings
   * @constructor
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {ZoonLocaleService} zLocaleSrv
   * @param {ZoonStoreService} _zStoreSrv - Manage zoon store
   * @param {ZoonSettingsHttpService} zSettingsHttpSrv
   */
  constructor(private _zUtilitiesSrv: ZoonUtilitiesService,
              private zLocaleSrv: ZoonLocaleService,
              private _zStoreSrv: ZoonStoreService,
              private zSettingsHttpSrv: ZoonSettingsHttpService) {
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
