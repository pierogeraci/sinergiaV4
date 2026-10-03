import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

// services
import {I18nService} from '../../../shared/services/i18n.service';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';
import {HttpUserService} from '../../services/http-user.service';
import {noSpacesValidator} from '../../../shared/services/no-space.service';
import {HttpProfileService} from '../../services/http-profile.service';

// settings
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';
import {WidgetResetPasswordComponent} from './components/widget-reset-password/widget-reset-password.component';

// interfaces
import {IProfile, IUser} from '../../models/interfaces';

// settings
import {Z_RESET_PASSWORD_DIALOG_CONFIG} from '../../models/settings';

@Component({
  selector: 'app-widget-user-form',
  standalone: false,
  templateUrl: './widget-user-form.component.html',
  styleUrl: './widget-user-form.component.scss'
})
export class WidgetUserFormComponent implements OnInit {

  // User's FormGroup
  userForm!: FormGroup;
  // check if is loading
  isLoading: boolean;
  // current language
  language: string;
  // id role
  idUser: string;
  // user Obj
  userObj: IUser;
  // default profile
  profiles: IProfile[];
  // manage view/hide password
  hidePassword: boolean;

  /**
   * constructor User form
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {FormBuilder} _fb
   * @param {I18nService} _I18nSrv
   * @param {SecondHeaderService} _SecondHeaderSrv
   * @param {MatDialog} _matDialog
   * @param {HttpUserService} _userSrv
   * @param {HttpProfileService} _profileSrv
   */
  constructor(private _router: Router,
              private _route: ActivatedRoute,
              private _fb: FormBuilder,
              private _I18nSrv: I18nService,
              private _SecondHeaderSrv: SecondHeaderService,
              private _matDialog: MatDialog,
              private _userSrv: HttpUserService,
              private _profileSrv: HttpProfileService) {
    // init var
    this.isLoading = false;
    this.idUser = '';
    this.userObj = undefined;
    this.profiles = [];
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
    this.hidePassword = true;

    // set display second line header
    //this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT);
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.userForm = this._fb.group({
      firstName: ['', [Validators.required]],
      lastName: ['', [Validators.required]],
      username: ['', [Validators.required, noSpacesValidator()]],
      password: ['', [Validators.required, noSpacesValidator()]],
      email: ['', [Validators.required, Validators.email]],
      enabled: [true],
      searchable: [true],
      defaultProfile: [undefined],
    });

    this._route.paramMap.subscribe(params => {
      this.idUser = params.get('id');
      if (this.idUser) {
        this.isLoading = true;

        // get all profiles
        this.getAllProfiles();

        this._userSrv.getUser(this.idUser)
          .subscribe({
            next: (response: IUser) => {
              this.userObj = response;
              this.setFormField();
              this.isLoading = false;
            },
            error: () => {
              this.isLoading = false;
              this._router.navigate(['organization-chart/users']);
              // visualizzazione errore gestito nel service
            }
          });
      }
    });
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Delete User
   */
  deleteUser(): void {
    if (!this.idUser) {
      return;
    }
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = 'dialog.confirm-dialog.delete-user-message'
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, Z_CONFIRM_DIALOG_CONFIG);
    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        if (response) {
          this.isLoading = true;
          this._userSrv.deleteUser(this.idUser)
            .subscribe({
              next: (response: any) => {
                this.isLoading = false;
                this._router.navigate(['organization-chart/users']);
              },
              error: (error: any) => {
                this.isLoading = false;
                // visualizzazione errore gestito nel service
              }
            });
        }
      });
  }

  /**
   * Set form field
   * @private
   */
  private setFormField(): void {
    // disabled fields
    if(!!this.idUser) {
      this.userForm.get('username')?.disable();
      this.userForm.get('password')?.disable();
    }
    this.userForm.get('firstName').setValue(this.userObj.firstName);
    this.userForm.get('lastName').setValue(this.userObj.lastName);
    this.userForm.get('username').setValue(this.userObj.username);
    this.userForm.get('email').setValue(this.userObj.email);
    this.userForm.get('password').setValue(this.userObj.password);
    this.userForm.get('enabled').setValue(this.userObj.enabled);
    this.userForm.get('searchable').setValue(this.userObj.searchable);
    this.userForm.get('defaultProfile').setValue(this.userObj.defaultProfile);
  }

  /**
   * Save User
   */
  saveUser(): void {
    const userObj: IUser = {
      firstName: this.userForm.get('firstName').value,
      lastName: this.userForm.get('lastName').value,
      username: this.userForm.get('username').value,
      email: this.userForm.get('email').value,
      password: this.userForm.get('password').value || null,
      enabled: this.userForm.get('enabled').value,
      searchable: this.userForm.get('searchable').value,
      defaultProfile: this.userForm.get('defaultProfile').value
    }

    this.isLoading = true;
    if (this.idUser) {
      this._userSrv.saveChangesUser(this.idUser, userObj)
        .subscribe({
          next: (response: any) => {
            this.userObj = response;
            this.setFormField();
            this.isLoading = false;
          },
          error: (error: any) => {
            this.isLoading = false;
            // visualizzazione errore gestito nel service
          }
        });
    } else {
      this._userSrv.saveNewUser(userObj)
        .subscribe({
          next: (response: any) => {
            this.isLoading = false;
            this._router.navigate(['organization-chart/user/' + response.id]);
          },
          error: (error: any) => {
            this.isLoading = false;
            // visualizzazione errore gestito nel service
          }
        });
    }
  }

  /**
   * Get all profiles
   * @private
   */
  private getAllProfiles(): void {
    this._profileSrv.getAllProfilesByUser(this.idUser).subscribe({
      next: (res) => {
        this.profiles = res;
      },
      error: () => {}
    });
  }

  /**
   * Reset Password
   */
  resetPassword(): void {

    if(!this.idUser) return;

    const config = Z_RESET_PASSWORD_DIALOG_CONFIG;
    config.data.message = 'reset-password-text'
    const resetPasswordDialog = this._matDialog.open(WidgetResetPasswordComponent, Z_RESET_PASSWORD_DIALOG_CONFIG);
    resetPasswordDialog.afterClosed()
      .subscribe((newPassword: string) => {

        if (!!newPassword) {
          this.isLoading = true;
          this._userSrv.resetPassword(this.idUser, newPassword).subscribe({
            next: (res) => { this.isLoading = false;},
            error: () => {this.isLoading = false;}
          });
        }
      });


  }

  /**
   * Compare for default profile selection
   * @returns boolean
   * profile ripresenta il profilo selezionato dentro la lista di profili che arrivano della chiamata
   * @param profile
   * @param control
   */
  compareProfiles = (profile?: IProfile | null, control?: IProfile | null): boolean => {
    return !!profile && !!control && profile.id === control.id;
  }
}
