import { HttpClient } from '@angular/common/http';
import { Component, ElementRef, ViewChild, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MarkdownComponent } from 'ngx-markdown';
import { finalize } from 'rxjs';

type ChatMessage = {
  id: number;
  role: 'user' | 'assistant';
  text: string;
  pending?: boolean;
  error?: boolean;
};

@Component({
  selector: 'app-bot-ui',
  imports: [FormsModule, MarkdownComponent],
  templateUrl: './bot-ui.html',
  styleUrl: './bot-ui.css'
})
export class BotUi {
  query = '';
  messages: ChatMessage[] = [];
  isLoading = false;
  private readonly http = inject(HttpClient);
  private nextMessageId = 0;

  @ViewChild('chatBody') private chatBody?: ElementRef<HTMLDivElement>;

  askAgent(): void {
    const question = this.query.trim();
    if (!question || this.isLoading) return;

    this.query = '';
    this.messages.push({ id: ++this.nextMessageId, role: 'user', text: question });
    const reply: ChatMessage = {
      id: ++this.nextMessageId,
      role: 'assistant',
      text: '',
      pending: true
    };
    this.messages.push(reply);
    this.isLoading = true;
    this.scrollToLatest();

    this.http.get(
      'http://localhost:9999/ebankbot/chat',
      { responseType: 'text', params: { query: question } }
    ).pipe(finalize(() => this.isLoading = false)).subscribe({
      next: response => {
        reply.text = response.trim() || 'The assistant returned an empty response.';
        reply.pending = false;
        this.scrollToLatest();
      },
      error: () => {
        reply.text = 'I could not reach the assistant. Check the connection and try again.';
        reply.pending = false;
        reply.error = true;
        this.scrollToLatest();
      }
    });
  }

  private scrollToLatest(): void {
    requestAnimationFrame(() => {
      const body = this.chatBody?.nativeElement;
      if (body) body.scrollTop = body.scrollHeight;
    });
  }
}
