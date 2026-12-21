# Community-Driven Social Learning Platform
## Software Requirements & Technical Development Document

**Document version:** 1.0
**Project status:** Development planning
**Development approach:** Local-first, incremental implementation
**Primary objective:** Build a platform where people can discover, organize, share, discuss, and collectively evaluate high-quality learning resources.

---

# 1. Project Overview

## 1.1 Product vision

Build a community-driven social learning platform that helps people find high-quality educational content and learn collaboratively.

Today, people use YouTube, blogs, documentation, PDFs, and other websites to learn. However, finding the right learning material can be difficult because resources are scattered, quality is inconsistent, and recommendations often lack context.

This application will allow users to create or join communities around specific learning topics. Members can organize learning content into modules, contribute resources directly to modules, vote on useful resources, and discuss what they learn.

## 1.2 Main objectives

1. Allow users to create and join learning communities.
2. Support both public and private communities.
3. Organize learning content using modules with resources directly inside each module.
4. Allow members to contribute different types of learning resources.
5. Let community members upvote and downvote resources.
6. Support discussions and threaded comments.
7. Provide community activity feeds and notifications.
8. Allow moderators to manage inappropriate content.
9. Make learning collaborative rather than simply consuming content.

## 1.3 Target users

- Students
- Software developers
- Professionals learning new skills
- Technical communities
- Trainers and educators
- People preparing for certifications or interviews
- Anyone interested in collaborative learning

---

# 2. Technology Stack

The following technology choices are fixed for the initial implementation.

## 2.1 Frontend

| Technology | Purpose |
|---|---|
| React | Frontend framework |
| TypeScript | Type safety |
| Vite | Development server and build tool |
| React Router | Navigation |
| Tailwind CSS | Styling |
| Axios | Backend API communication |
| React Context | Initial authentication/global state management |

Use a modular component-based architecture.

## 2.2 Backend

| Technology | Purpose |
|---|---|
| Java 8 | Programming language |
| Spring Boot 2.7.18 | Backend framework |
| Spring Web MVC | REST APIs |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database operations |
| Hibernate | ORM |
| Maven | Dependency management |
| JWT | API authentication |
| Spring OAuth2 Client | Google login |
| Bean Validation | Request validation |

**Important compatibility note:** Java 8 with Spring Boot 2.7.18 is a legacy, end-of-life combination. Keep it for the initial requested development environment, but plan to upgrade to Java 17 or later and a supported Spring Boot version before production deployment.

## 2.3 Database

- PostgreSQL
- Flyway for database migrations
- UUID primary keys
- TIMESTAMPTZ for timestamps

## 2.4 Development environment

Initially, everything should run locally.

Suggested local setup:

- Frontend: `http://localhost:5173`
- Backend: `http://localhost:8080`
- PostgreSQL: `localhost:5432`

Docker Compose can be used to run PostgreSQL locally.

---

# 3. User Roles and Permissions

The application will have three community roles.

## 3.1 Owner

The person who creates the community.

Permissions:
- Edit community details.
- Change community visibility.
- Invite members.
- Manage moderators.
- Remove members.
- Review reports.
- Hide or remove inappropriate content.
- Manage all community modules and resources.

## 3.2 Moderator

Permissions:
- Review reported content.
- Hide or remove inappropriate content.
- Manage community members, subject to owner-defined permissions.
- Manage invitations.
- Help maintain community quality.

## 3.3 Member

Permissions:
- View accessible community content.
- Create modules.
- Create modules and share resources in them.
- Share learning resources.
- Upvote and downvote resources.
- Comment and reply to comments.
- Participate in discussions.
- Report inappropriate content.
- Edit or delete their own contributions.

All community members can contribute content. Content should be visible immediately after submission. Moderators can review and hide it later.

---

# 4. Functional Requirements

## 4.1 Authentication and user management

Users must be able to:

- Register using email and password.
- Log in using email and password.
- Log in using Google.
- Log out.
- Refresh their authentication session.
- View and update their profile.
- Change their profile image.
- Update their name and biography.

User profile information:

- User ID
- Username
- Full name
- Email
- Profile image
- Biography
- Registration date

Authentication requirements:

- Passwords must be securely hashed using BCrypt.
- Use short-lived JWT access tokens.
- Use securely stored, hashed refresh tokens.
- Validate user status before granting access.
- Never store plaintext passwords or refresh tokens.

## 4.2 Community management

Users must be able to:

- Create communities.
- Browse public communities.
- Search communities.
- View community details.
- Join public communities.
- Request access to private communities.
- Accept invitations to private communities.
- Leave communities.
- View their joined communities.

Community information:

- Name
- Unique slug
- Description
- Cover image
- Visibility: PUBLIC or PRIVATE
- Owner
- Creation date
- Member count

### Public communities

- Anyone can discover and view the community.
- Users can join without approval.
- Only members can contribute, vote, and comment.

### Private communities

- Only members can access community content.
- Users can request membership.
- Owner or moderator can approve or reject requests.
- Authorized members can generate invitation links.
- Invitation links can have expiration dates and usage limits.

Private community data must never be exposed to unauthorized users through search results, feeds, or APIs.

## 4.3 Module management

A community contains modules.

Example:

Community: Java Learning

Modules:
- Core Java
- Collections
- Multithreading
- Spring Boot
- Microservices

Any community member can create a module. Learning resources are added directly to a module.

Module information:

- Module ID
- Community ID
- Title
- Description
- Created by
- Display position
- Created date

Features:

- Create module.
- View modules.
- Edit module.
- Delete module.
- Reorder modules.

## 4.4 Learning resource management

Members can share learning resources directly inside a module.

Resource categories:

1. Video (YouTube)
2. Blog / article (for example, Medium)
3. PDFs
4. Documentation links

Resource information:

- Resource ID
- Module ID
- Title
- Description
- Resource category
- Resource URL
- Optional PDF storage key
- Created by
- Creation date
- Updated date
- Moderation status

Features:

- Add resource.
- View resource.
- Edit own resource.
- Delete own resource.
- Open the original resource.
- View resource details.
- Report resource.

Resources should become visible immediately after submission.

Moderation status:

- PUBLISHED
- HIDDEN
- REMOVED

For the first version, PDF uploads can be implemented using local file storage during development. Design the storage service so it can later be replaced by S3-compatible object storage.

## 4.5 Resource voting

Members should be able to evaluate resource quality.

Voting rules:

- One active vote per user per resource.
- Upvote: +1.
- Downvote: -1.
- Users can change their vote.
- Users can remove their vote.
- Only community members can vote.

Resource score:

`Net score = Total upvotes - Total downvotes`

Resource sorting:

- Most popular
- Newest
- Oldest

Use database queries to calculate vote totals initially. Avoid unnecessary denormalized counters until performance requires them.

## 4.6 Comments and discussions

Users should be able to discuss learning resources.

Features:

- Add comments.
- Reply to comments.
- View comment threads.
- Edit own comments.
- Delete own comments.
- Report inappropriate comments in a future moderation enhancement.

Comment information:

- Comment ID
- Resource ID
- User ID
- Parent comment ID
- Comment content
- Created date
- Updated date

A reply must belong to the same resource as its parent comment.

## 4.7 Community activity

The application should show community activities such as:

- New module created.
- New resource shared in a module.
- New learning resource shared.
- New comment added.
- Member joined.
- Resource received votes.

Activity should be visible to authorized community members only.

## 4.8 Notifications

Users should receive notifications for relevant activities, such as:

- Someone replied to their comment.
- Their resource received a response.
- Their private community request was approved or rejected.
- They were invited to a community.
- A moderator took action on their contribution.

Notification features:

- View notifications.
- Mark notification as read.
- Mark all as read.
- Display unread notification count.

---

# 5. Application Screens

## 5.1 Authentication screens

- Login
- Register
- Google login
- Forgot password (future enhancement)

## 5.2 Main application screens

### Home dashboard

Display:
- Recent activity from joined communities.
- Recently shared resources.
- Popular learning resources.
- Recommended public communities.

### Explore communities

Display:
- Public communities.
- Search bar.
- Community descriptions.
- Member counts.
- Join buttons.

### My communities

Display:
- Communities joined by the user.
- Community role.
- Recent activity.

### Create community

Form fields:
- Community name
- Description
- Cover image
- Public/private visibility

### Community details

Tabs:
- Overview
- Modules
- Discussions
- Activity
- Members

### Module details

Display:
- Module description.
- Resources.
- Resource counts.
- Create module action (community members).
- Resource sorting and resource creation.

### Resource details

Display:
- Resource title.
- Description.
- Resource type.
- Original link.
- Vote score.
- Upvote/downvote controls.
- Comments and replies.
- Report action.

### User profile

Display:
- User information.
- Contributions.
- Joined communities.
- Saved resources (future enhancement).

---

# 6. Database Design

Use PostgreSQL with UUID primary keys.

The following tables form the initial database model.

## 6.1 Users and authentication

### users

- id UUID PRIMARY KEY
- username VARCHAR UNIQUE
- email VARCHAR UNIQUE
- password_hash VARCHAR NULL
- full_name VARCHAR
- profile_image VARCHAR NULL
- bio TEXT NULL
- is_active BOOLEAN
- created_at TIMESTAMPTZ
- updated_at TIMESTAMPTZ

### auth_identities

Supports Google authentication.

- id UUID PRIMARY KEY
- user_id UUID REFERENCES users(id)
- provider VARCHAR
- provider_user_id VARCHAR
- created_at TIMESTAMPTZ

Unique constraint: provider + provider_user_id.

### refresh_tokens

- id UUID PRIMARY KEY
- user_id UUID REFERENCES users(id)
- token_hash VARCHAR
- expires_at TIMESTAMPTZ
- revoked_at TIMESTAMPTZ NULL
- created_at TIMESTAMPTZ

## 6.2 Community tables

### communities

- id UUID PRIMARY KEY
- name VARCHAR
- slug VARCHAR UNIQUE
- description TEXT
- image_url VARCHAR NULL
- visibility VARCHAR
- owner_id UUID REFERENCES users(id)
- created_at TIMESTAMPTZ
- updated_at TIMESTAMPTZ

### community_members

- id UUID PRIMARY KEY
- community_id UUID REFERENCES communities(id)
- user_id UUID REFERENCES users(id)
- role VARCHAR
- joined_at TIMESTAMPTZ

Unique constraint: community_id + user_id.

### join_requests

- id UUID PRIMARY KEY
- community_id UUID REFERENCES communities(id)
- user_id UUID REFERENCES users(id)
- status VARCHAR
- reviewed_by UUID REFERENCES users(id)
- created_at TIMESTAMPTZ
- reviewed_at TIMESTAMPTZ NULL

## 6.3 Learning content tables

### modules

- id UUID PRIMARY KEY
- community_id UUID REFERENCES communities(id)
- title VARCHAR
- description TEXT
- created_by UUID REFERENCES users(id)
- position INTEGER
- created_at TIMESTAMPTZ

## 6.4 Resource tables

### resources

- id UUID PRIMARY KEY
- module_id UUID REFERENCES modules(id)
- created_by UUID REFERENCES users(id)
- title VARCHAR
- description TEXT
- resource_type VARCHAR
- resource_url TEXT NULL
- file_key TEXT NULL
- status VARCHAR
- created_at TIMESTAMPTZ
- updated_at TIMESTAMPTZ

### resource_votes

- id UUID PRIMARY KEY
- resource_id UUID REFERENCES resources(id)
- user_id UUID REFERENCES users(id)
- vote_type SMALLINT
- created_at TIMESTAMPTZ
- updated_at TIMESTAMPTZ

Unique constraint: resource_id + user_id.

Check constraint: vote_type must be either +1 or -1.

### comments

- id UUID PRIMARY KEY
- resource_id UUID REFERENCES resources(id)
- user_id UUID REFERENCES users(id)
- parent_comment_id UUID REFERENCES comments(id) NULL
- content TEXT
- created_at TIMESTAMPTZ
- updated_at TIMESTAMPTZ

## 6.5 Invitation and moderation tables

### invitation_links

- id UUID PRIMARY KEY
- community_id UUID REFERENCES communities(id)
- token_hash VARCHAR
- created_by UUID REFERENCES users(id)
- expires_at TIMESTAMPTZ NULL
- max_uses INTEGER NULL
- usage_count INTEGER
- is_active BOOLEAN
- created_at TIMESTAMPTZ

### content_reports

- id UUID PRIMARY KEY
- reporter_id UUID REFERENCES users(id)
- resource_id UUID REFERENCES resources(id)
- reason VARCHAR
- description TEXT
- status VARCHAR
- reviewed_by UUID REFERENCES users(id) NULL
- created_at TIMESTAMPTZ
- reviewed_at TIMESTAMPTZ NULL

## 6.6 Activity and notification tables

### activity_events

- id UUID PRIMARY KEY
- community_id UUID REFERENCES communities(id)
- actor_id UUID REFERENCES users(id)
- event_type VARCHAR
- entity_type VARCHAR
- entity_id UUID
- created_at TIMESTAMPTZ

### notifications

- id UUID PRIMARY KEY
- user_id UUID REFERENCES users(id)
- actor_id UUID REFERENCES users(id) NULL
- type VARCHAR
- reference_id UUID NULL
- is_read BOOLEAN
- created_at TIMESTAMPTZ

For generic entity references such as entity_id and reference_id, validate the corresponding entity in the application service layer. These generic references do not automatically provide foreign-key integrity.

## 6.7 Database rules

- Use UUID primary keys.
- Add foreign keys and appropriate indexes.
- Use database constraints for unique values and valid enum-like values.
- Add indexes for common community, resource, vote, comment, and notification queries.
- Validate parent-child relationships in service transactions.
- Ensure the community owner is automatically added as an OWNER member when the community is created.
- Use Flyway SQL migrations; do not rely on Hibernate schema auto-update in production.

Suggested migrations:

- V1: Users and authentication
- V2: Communities and memberships
- V3: Initial learning content schema (legacy)
- V4: Join requests, invitations, moderation, activity, and notifications
- V5: Targeted invitation support
- V6: Move existing resources to modules and flatten learning content
- V7: Normalize video and blog resource categories

---

# 7. Backend Architecture

Use a layered Spring Boot architecture.

Suggested directory structure:

```text
backend/
└── src/
    └── main/
        ├── java/com/learningplatform/
        │   ├── LearningPlatformApplication.java
        │   ├── config/
        │   ├── security/
        │   ├── controller/
        │   ├── service/
        │   ├── repository/
        │   ├── entity/
        │   ├── dto/
        │   ├── enums/
        │   ├── mapper/
        │   └── exception/
        └── resources/
            ├── application.yml
            └── db/migration/
```

Responsibilities:

- **Controller:** HTTP requests and responses.
- **Service:** Business logic and authorization.
- **Repository:** Database access.
- **Entity:** JPA database models.
- **DTO:** API request and response models.
- **Mapper:** Entity-to-DTO conversion.
- **Security:** JWT authentication and authorization.
- **Exception:** Centralized error handling.

Do not expose JPA entities directly from REST controllers.

Use DTO validation and a consistent API error response format.

---

# 8. REST API Specifications

Base URL:

`/api/v1`

## 8.1 Authentication APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /auth/register | Register user |
| POST | /auth/login | Login |
| POST | /auth/refresh | Refresh access token |
| POST | /auth/logout | Logout |
| GET | /users/me | Current user |
| PATCH | /users/me | Update profile |

Google OAuth login should also be supported through Spring Security OAuth2 Client.

## 8.2 Community APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /communities | Create community |
| GET | /communities | Browse public communities |
| GET | /communities/{id} | Community details |
| PATCH | /communities/{id} | Update community |
| POST | /communities/{id}/join | Join or request access |
| DELETE | /communities/{id}/members/me | Leave community |
| GET | /communities/{id}/members | List members |
| PATCH | /communities/{id}/members/{userId} | Update member role |

## 8.3 Module APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /communities/{id}/modules | Create module |
| GET | /communities/{id}/modules | List modules |
| GET | /modules/{id} | Module details |
| PATCH | /modules/{id} | Update module |
| DELETE | /modules/{id} | Delete module |
## 8.4 Resource APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /modules/{id}/resources | Add resource |
| GET | /modules/{id}/resources | List resources |
| GET | /resources/{id} | Resource details |
| PATCH | /resources/{id} | Update resource |
| DELETE | /resources/{id} | Delete resource |
| POST | /resources/{id}/vote | Create or update vote |
| DELETE | /resources/{id}/vote | Remove vote |
| POST | /resources/{id}/comments | Add comment |
| GET | /resources/{id}/comments | List comments |
| POST | /comments/{id}/replies | Reply to comment |

## 8.5 Moderation and community APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /communities/{id}/invitations | Create invitation |
| POST | /invitations/{token}/accept | Accept invitation |
| GET | /communities/{id}/join-requests | List requests |
| PATCH | /join-requests/{id} | Approve or reject |
| POST | /resources/{id}/reports | Report resource |
| PATCH | /reports/{id} | Review report |
| GET | /communities/{id}/activity | Community activity |
| GET | /users/me/notifications | User notifications |

All endpoints must enforce authorization in the backend, not just the React interface.

---

# 9. Frontend Architecture

Suggested directory structure:

```text
frontend/
├── public/
├── src/
│   ├── assets/
│   ├── components/
│   │   ├── common/
│   │   ├── community/
│   │   ├── modules/
│   │   └── resources/
│   ├── pages/
│   │   ├── auth/
│   │   ├── dashboard/
│   │   ├── communities/
│   │   ├── modules/
│   │   └── profile/
│   ├── layouts/
│   ├── routes/
│   ├── services/
│   ├── hooks/
│   ├── context/
│   ├── types/
│   ├── utils/
│   ├── App.tsx
│   └── main.tsx
├── index.html
├── package.json
└── vite.config.ts
```

Frontend requirements:

- Responsive design.
- Reusable UI components.
- Protected routes.
- Centralized API client.
- Loading states.
- Error handling.
- Form validation.
- Empty states.
- Pagination for large lists.
- Accessible controls.

Keep API calls in service modules rather than placing Axios logic directly in every component.

---

# 10. Security Requirements

1. Use BCrypt for password hashing.
2. Use JWT authentication.
3. Store refresh tokens as hashes.
4. Validate community membership for private content.
5. Verify user permissions on every protected backend operation.
6. Prevent users from voting multiple times on the same resource.
7. Validate URLs and resource types.
8. Prevent unauthorized resource modification.
9. Prevent users from changing their own role to OWNER or MODERATOR.
10. Store invitation tokens as hashes.
11. Apply invitation expiration and usage limits transactionally.
12. Validate file types and file sizes for PDF uploads.
13. Avoid exposing internal exceptions or database details in API responses.
14. Configure CORS for the local React development origin.
15. Use HTTPS and secure cookie/token practices before production.

---

# 11. Development Phases

Development must be incremental. Do not generate the entire application in one step.

## Phase 1: Project setup

- Create project directories.
- Configure Spring Boot and Maven.
- Configure React, Vite, and TypeScript.
- Configure PostgreSQL.
- Configure Flyway.
- Connect backend to database.
- Verify frontend-backend connectivity.

**Deliverable:** Both applications run locally.

## Phase 2: Authentication

- User registration.
- Email/password login.
- JWT generation and validation.
- Refresh tokens.
- Google login.
- Current-user endpoint.
- React authentication screens.

**Deliverable:** Users can register and log in.

## Phase 3: Community management

- Community creation.
- Public community browsing.
- Joining communities.
- Private join requests.
- Member management.
- Community screens.

**Deliverable:** Users can create and join communities.

## Phase 4: Modules

- Module CRUD.
- Ordering modules.
- React module screens.

**Deliverable:** Users can organize learning topics.

## Phase 5: Resource management

- Add YouTube links.
- Add articles.
- Add documentation links.
- Upload PDFs.
- List resources.
- Edit and delete resources.

**Deliverable:** Users can share learning resources.

## Phase 6: Voting and discussions

- Upvote/downvote.
- Vote changes and removal.
- Resource score.
- Comments.
- Replies.
- Sorting.

**Deliverable:** Members can evaluate and discuss resources.

## Phase 7: Moderation

- Invitations.
- Join request approval.
- Resource reporting.
- Content hiding and removal.
- Moderator management.

**Deliverable:** Community moderation works.

## Phase 8: Activity and notifications

- Activity events.
- Community activity feed.
- Notification generation.
- Notification list.
- Read/unread management.

**Deliverable:** Users can follow community activity.

## Phase 9: Testing and refinement

- Backend unit tests.
- Backend integration tests.
- Frontend component tests.
- API authorization tests.
- End-to-end testing.
- Responsive UI testing.
- Bug fixes.

**Deliverable:** Stable local MVP.

---

# 12. Testing Requirements

Important scenarios:

### Authentication
- Register with valid details.
- Reject duplicate email.
- Reject invalid login.
- Validate expired access tokens.
- Refresh and revoke sessions.
- Verify Google login account linking.

### Communities
- Create public community.
- Create private community.
- Join public community.
- Request access to private community.
- Reject unauthorized private community access.
- Verify owner membership.

### Modules
- Create module as member.
- Prevent unauthorized edits.
- Verify deletion behavior.

### Resources
- Add each supported resource type.
- Validate invalid URLs.
- Upload a valid PDF.
- Reject unsupported files.
- Hide a resource.
- Verify private community resource access.

### Voting
- Upvote resource.
- Downvote resource.
- Change vote.
- Remove vote.
- Prevent duplicate votes.
- Prevent voting without membership.

### Comments
- Add comment.
- Reply to comment.
- Reject a reply belonging to another resource.
- Edit own comment.
- Reject unauthorized edits.

### Moderation
- Report resource.
- Review report.
- Hide resource.
- Verify hidden content is not shown to normal members.

---

# 13. Initial MVP Scope

The first working version should include:

- Email/password authentication.
- Google login.
- User profiles.
- Public and private communities.
- Community membership and invitations.
- Modules with resources directly inside them.
- YouTube, article, PDF, and documentation resources.
- Resource voting.
- Comments and replies.
- Basic moderation.
- Basic activity feed.

Advanced recommendations, gamification, real-time chat, AI-generated learning paths, and advanced analytics should be deferred until the core application is stable.

---

# 14. Instructions for GPT Astra

Use this document as the authoritative project specification.

Follow these development rules:

1. Build the application incrementally, phase by phase.
2. Do not skip agreed requirements.
3. Do not silently change the technology stack.
4. Use Java 8 and Spring Boot 2.7.18 for the initial backend.
5. Use React + TypeScript + Vite for the frontend.
6. Use PostgreSQL and Flyway.
7. Use Spring Data JPA and Hibernate, not Prisma.
8. Use DTOs for REST requests and responses.
9. Keep controllers thin and put business logic in services.
10. Use proper validation and centralized exception handling.
11. Implement backend authorization for every protected operation.
12. Generate complete, runnable code rather than disconnected snippets.
13. Include file paths whenever generating code.
14. Include Maven dependencies and configuration changes when needed.
15. Include SQL Flyway migration scripts for database changes.
16. Include instructions to run and test each phase.
17. Do not proceed to the next phase until the current phase is working.
18. When changing existing files, preserve previously implemented functionality.
19. Do not introduce unnecessary libraries.
20. Explain important design decisions and assumptions.

## Required output for each development task

For every phase, provide:

- Objective.
- Files to create or modify.
- Complete source code.
- Database migration scripts, if needed.
- Configuration changes.
- Commands to run.
- API endpoints and example requests.
- Testing steps.
- Expected results.
- Common errors and their solutions.

## First task to give GPT Astra

Start with Phase 1: Project Setup.

Before generating code:

1. Review the complete project requirements.
2. Confirm the backend and frontend architecture.
3. Propose the complete project folder structure.
4. List the required Maven dependencies.
5. List the required frontend dependencies.
6. Design the local PostgreSQL configuration.
7. Create the initial Flyway migration strategy.
8. Then generate the complete Phase 1 implementation.

Do not implement authentication or business features during Phase 1. First ensure the backend, frontend, and PostgreSQL database run successfully together.

---

# 15. Definition of Success

The MVP is considered successful when:

- A user can register and log in.
- A user can create a public or private community.
- Other users can join or request access.
- Members can create modules and add resources directly to them.
- Members can share learning resources.
- Members can vote on resources.
- Members can comment and reply.
- Community members can see relevant activity.
- Moderators can review reports and hide inappropriate content.
- Private community content is protected.
- The complete application runs locally with React, Spring Boot, and PostgreSQL.

**Final product goal:** Create a trusted, community-driven learning platform where the quality of learning resources improves through collective contributions, voting, and discussion.
