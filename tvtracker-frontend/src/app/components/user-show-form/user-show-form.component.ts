import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { UserShowDto } from '../../models/userShowDto';
import { ShowStatus } from '../../models/showStatus';

@Component({
  selector: 'user-show-form',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './user-show-form.component.html',
  styleUrl: './user-show-form.component.scss'
})
export class UserShowFormComponent {

  @Input({ required: true })
  userShow!: UserShowDto;

  @Input()
  unwatchedEpisodeCount = 0;

  statuses = Object.values(ShowStatus);

  @Output()
  save = new EventEmitter<UserShowDto>();


  onSave(): void {
    this.save.emit({
      ...this.userShow
    });
  }
}