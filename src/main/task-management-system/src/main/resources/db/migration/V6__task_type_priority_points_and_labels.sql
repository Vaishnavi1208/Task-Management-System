ALTER TABLE public.tasks
    ADD COLUMN type varchar(255) NOT NULL DEFAULT 'TASK'
        CHECK (type IN ('TASK', 'STORY', 'BUG')),
    ADD COLUMN priority varchar(255) NOT NULL DEFAULT 'MEDIUM'
        CHECK (priority IN ('HIGHEST', 'HIGH', 'MEDIUM', 'LOW', 'LOWEST')),
    ADD COLUMN storypoints integer CHECK (storypoints BETWEEN 0 AND 100);

CREATE TABLE public.task_labels (
    task_id bigint NOT NULL REFERENCES public.tasks (taskid),
    label varchar(50) NOT NULL,
    PRIMARY KEY (task_id, label)
);

CREATE INDEX idx_task_labels_label ON public.task_labels (label);
